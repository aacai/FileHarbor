use super::{c_char, ret_json, CStr};
use hapsigner::{SigningAlgorithm, SigningKey, SigningMaterial};
use rsa::pkcs8::DecodePrivateKey;
use serde_json::{json, Value};
use std::{
    fs::{self, File},
    io::Write,
    path::Path,
};
use tempfile::NamedTempFile;

type Job<T> = Result<T, &'static str>;
fn required<'a>(args: &'a Value, field: &str) -> Job<&'a str> {
    args[field]
        .as_str()
        .filter(|s| !s.is_empty())
        .ok_or("缺少必要参数")
}

fn load_key(key: &Value) -> Job<SigningKey> {
    let bytes = fs::read(required(key, "filePath")?).map_err(|_| "无法读取密钥库，请重新导入")?;
    let pwd = required(key, "storePassword")?;
    let pass = key["keyPassword"]
        .as_str()
        .filter(|p| !p.is_empty())
        .unwrap_or(pwd);
    SigningKey::from_keystore(&bytes, pwd, required(key, "alias")?, pass)
        .map_err(|_| "密钥库格式、别名或密码不正确")
}

fn sign_apk(input: &Path, out: &Path, mut key: SigningKey) -> Job<()> {
    use apksig::{
        apk_signer::{ApkSignerBuilder, SignerConfigBuilder},
        key_config::PrivateKey,
    };
    let der = &key.private_key_der;
    let private = if let Ok(k) = rsa::RsaPrivateKey::from_pkcs8_der(der) {
        PrivateKey::Rsa(Box::new(k))
    } else if let Ok(k) = p256::ecdsa::SigningKey::from_pkcs8_der(der) {
        PrivateKey::EcP256(Box::new(k))
    } else if let Ok(k) = p384::ecdsa::SigningKey::from_pkcs8_der(der) {
        PrivateKey::EcP384(Box::new(k))
    } else {
        return Err("APK 需要 RSA 或 P-256/P-384 私钥");
    };
    let config = SignerConfigBuilder::from_private_key(
        "CERT",
        private,
        std::mem::take(&mut key.cert_chain),
        false,
    )
    .map_err(|_| "签名证书无效")?
    .build();
    let mut signer = ApkSignerBuilder::new(vec![config])
        .map_err(|_| "无法创建签名器")?
        .set_input_apk_file(input)
        .set_output_apk_file(out)
        .set_v4_signing_enabled(false)
        .map_err(|_| "签名方案不可用")?
        .build()
        .map_err(|_| "无法初始化 APK 签名")?;
    signer.sign().map_err(|_| "APK 签名失败")?;
    let result = apksig::apk_verifier::Builder::from_file(out)
        .build()
        .verify()
        .map_err(|_| "无法验证 APK")?;
    if !result.is_verified() {
        return Err("输出 APK 验签失败");
    }
    Ok(())
}

fn bundle(input: &Path) -> Option<String> {
    use std::io::Read;
    let mut zip = zip::ZipArchive::new(File::open(input).ok()?).ok()?;
    for name in ["module.json", "config.json"] {
        if let Ok(entry) = zip.by_name(name) {
            let manifest: Value = serde_json::from_reader(entry.take(4 * 1024 * 1024)).ok()?;
            return manifest["app"]["bundleName"]
                .as_str()
                .filter(|v| !v.is_empty())
                .map(str::to_owned);
        }
    }
    None
}

fn profile_cache(args: &Value, app: &str, key: &SigningKey) -> Option<std::path::PathBuf> {
    Some(
        Path::new(required(args, "profileDir").ok()?)
            .join(profile_name(app, key.cert_chain.first()?)),
    )
}
fn profile_name(app: &str, der: &[u8]) -> String {
    use sha2::{Digest, Sha256};
    let id = Sha256::new()
        .chain_update(Sha256::digest(der))
        .chain_update(app)
        .finalize();
    format!("fh-{id:x}.p7b")
}

fn matches_app(data: &[u8], app: &str, key: &SigningKey) -> bool {
    profile_details(data)
        .is_some_and(|(name, der, _)| name == app && key.cert_chain.first() == Some(&der))
}
fn profile_details(data: &[u8]) -> Option<(String, Vec<u8>, String)> {
    use base64::Engine;
    let Ok(signed) = hapsigner::ProfileVerifier::verify(data) else {
        return None;
    };
    let Ok(doc) = serde_json::from_slice::<Value>(&signed.content) else {
        return None;
    };
    let field = match doc["type"].as_str() {
        Some("debug") => "development-certificate",
        Some("release") => "distribution-certificate",
        _ => return None,
    };
    let Some(cert) = doc["bundle-info"][field].as_str() else {
        return None;
    };
    let encoded = cert
        .replace("-----BEGIN CERTIFICATE-----", "")
        .replace("-----END CERTIFICATE-----", "")
        .split_ascii_whitespace()
        .collect::<String>();
    let Ok(der) = base64::engine::general_purpose::STANDARD.decode(encoded) else {
        return None;
    };
    let name = required(&doc["bundle-info"], "bundle-name").ok()?;
    if der.is_empty() {
        return None;
    }
    Some((name.to_owned(), der, doc["type"].as_str()?.to_owned()))
}

fn managed_name(name: &str) -> bool {
    name.strip_prefix("fh-")
        .and_then(|s| s.strip_suffix(".p7b"))
        .is_some_and(|s| s.len() == 64 && s.bytes().all(|c| c.is_ascii_hexdigit()))
}

fn profiles(args: &Value, op: &str) -> Job<Value> {
    use sha2::{Digest, Sha256};
    let dir = Path::new(required(args, "profileDir")?);
    let target = args["member"].as_str().unwrap_or("");
    if !target.is_empty() && !managed_name(target) {
        return Err("授权编号无效");
    }
    if op == "deleteProfile" {
        if target.is_empty() {
            return Err("未指定授权");
        }
        fs::remove_file(dir.join(target)).map_err(|_| "删除授权失败")?;
    } else if op == "importProfile" {
        let data = fs::read(required(args, "profilePath")?).map_err(|_| "读取授权失败")?;
        let (app, der, _) = profile_details(&data).ok_or("授权格式或签名无效")?;
        let name = profile_name(&app, &der);
        if !target.is_empty() && target != name {
            return Err("包名或证书不一致，请作为新授权导入");
        }
        let mut file = NamedTempFile::new_in(dir).map_err(|_| "无法创建授权副本")?;
        file.write_all(&data).map_err(|_| "无法写入授权")?;
        if target.is_empty() {
            file.persist_noclobber(dir.join(name))
                .map_err(|_| "无法新增授权，已有记录请点更换")?;
        } else {
            file.persist(dir.join(name)).map_err(|_| "更换授权失败")?;
        }
    }
    let mut items = Vec::new();
    for entry in fs::read_dir(dir).map_err(|_| "无法读取授权目录")?.flatten() {
        let name = entry.file_name().to_string_lossy().into_owned();
        if !managed_name(&name) || !entry.file_type().is_ok_and(|t| t.is_file()) {
            continue;
        }
        let mut row = json!({"id":name,"app":"无法识别的授权","fingerprint":"","kind":""});
        if let Some((app, der, kind)) = fs::read(entry.path())
            .ok()
            .and_then(|d| profile_details(&d))
        {
            row = json!({"id":name,"app":app,"fingerprint":format!("{:X}",Sha256::digest(der)),"kind":kind});
        }
        items.push(row);
    }
    items.sort_by(|a, b| a["app"].as_str().cmp(&b["app"].as_str()));
    Ok(json!({"ok":true,"items":items}))
}

fn sign_hap(input: &Path, out: &Path, mut key: SigningKey, profile: Vec<u8>) -> Job<()> {
    let algorithm = if rsa::RsaPrivateKey::from_pkcs8_der(&key.private_key_der).is_ok() {
        SigningAlgorithm::RsaPssSha256
    } else if p384::ecdsa::SigningKey::from_pkcs8_der(&key.private_key_der).is_ok() {
        SigningAlgorithm::EcdsaSha384
    } else {
        SigningAlgorithm::EcdsaSha256
    };

    let material = SigningMaterial::from_der(
        std::mem::take(&mut key.private_key_der),
        std::mem::take(&mut key.cert_chain),
        profile,
        algorithm,
    )
    .map_err(|_| "授权文件或证书无效")?;
    hapsigner::HapSigner::new(material, Default::default())
        .sign_file(input, out)
        .map_err(|_error| {
            #[cfg(test)]
            eprintln!("{_error:?}");
            "HAP 签名失败，请核对应用、证书及授权文件"
        })?;
    let data = fs::read(out).map_err(|_| "无法读取输出文件")?;
    hapsigner::ApplicationVerifier::new(&data)
        .verify(hapsigner::InputFormat::Zip)
        .map_err(|_| "输出 HAP 验签失败")?;
    Ok(())
}

fn replace_entry(input: &Path, out: &mut File, member: &str, replacement: &Path) -> Job<()> {
    use zip::{write::SimpleFileOptions, ZipArchive, ZipWriter};
    let mut archive =
        ZipArchive::new(File::open(input).map_err(|_| "无法读取包")?).map_err(|_| "无效的 HAP")?;
    let mut writer = ZipWriter::new(out);
    let mut found = false;
    for index in 0..archive.len() {
        let entry = archive.by_index(index).map_err(|_| "无法读取包内条目")?;
        if entry.enclosed_name().is_none()
            || entry.is_symlink()
            || entry.name().contains('\\')
            || entry.name().split('/').any(|s| s == "..")
        {
            return Err("包内存在不安全路径");
        }
        if entry.name() == member {
            if entry.is_dir() || found {
                return Err("请选择唯一的文件条目");
            }
            let mut src = File::open(replacement).map_err(|_| "无法读取替换文件")?;
            let opts = SimpleFileOptions::default()
                .compression_method(entry.compression())
                .unix_permissions(entry.unix_mode().unwrap_or(0o644))
                .with_alignment(4);
            writer
                .start_file(member, opts)
                .map_err(|_| "无法写入条目")?;
            std::io::copy(&mut src, &mut writer).map_err(|_| "替换失败")?;
            found = true;
        } else {
            writer
                .raw_copy_file(entry)
                .map_err(|_| "复制包内条目失败")?;
        }
    }
    if !found {
        return Err("未找到目标条目");
    }
    writer.finish().map_err(|_| "无法完成打包")?;
    Ok(())
}

fn process(args: &Value) -> Job<Value> {
    let op = required(args, "operation")?;
    if matches!(op, "listProfiles" | "importProfile" | "deleteProfile") {
        return profiles(args, op);
    }
    if op == "verify" {
        load_key(&args["key"])?;
        return Ok(json!({"ok":true}));
    }
    let input = Path::new(required(args, "input")?);
    if op == "smali" {
        #[cfg(feature = "smali")]
        {
            let output = required(args, "output")?;
            super::java::from_smali(input, Path::new(output))?;
            return Ok(json!({"ok":true,"path":output}));
        }
        #[cfg(not(feature = "smali"))]
        return Err("构建未启用 Smali 源码汇编，请使用 DEX 类浏览");
    }
    let ext = input
        .extension()
        .and_then(|s| s.to_str())
        .unwrap_or("")
        .to_ascii_lowercase();
    if !matches!(ext.as_str(), "apk" | "hap" | "hsp") {
        return Err("不支持的包格式");
    }
    let stem = input
        .file_stem()
        .and_then(|s| s.to_str())
        .ok_or("文件名无效")?;
    let suffix = if op == "replace" {
        "unsigned"
    } else {
        "signed"
    };
    let mut output = input.with_file_name(format!("{stem}_{suffix}.{ext}"));
    if op == "sign" && output.exists() {
        output = (2..=9999)
            .map(|i| input.with_file_name(format!("{stem}_{suffix}_{i}.{ext}")))
            .find(|p| !p.exists())
            .ok_or("签名副本过多，请清理目录")?;
    }
    if output.exists() {
        return Err("输出文件已存在，请先重命名");
    }
    let mut temp =
        NamedTempFile::new_in(input.parent().ok_or("目录无效")?).map_err(|_| "无法创建临时文件")?;
    match op {
        "replace" if ext != "apk" => replace_entry(
            input,
            temp.as_file_mut(),
            required(args, "member")?,
            Path::new(required(args, "replacement")?),
        )?,
        "sign" => {
            let key = load_key(&args["key"])?;
            if ext == "apk" {
                sign_apk(input, temp.path(), key)?;
            } else {
                let app = bundle(input);
                let cache = app.as_deref().and_then(|a| profile_cache(args, a, &key));
                let selected = required(args, "profilePath").ok();
                let adjacent = input.with_extension("p7b");
                let path = selected
                    .map(Path::new)
                    .or(cache.as_deref().filter(|p| p.is_file()))
                    .or_else(|| adjacent.is_file().then_some(adjacent.as_path()));
                let pick =
                    json!({"ok":false,"pickProfile":true,"message":"请选择匹配的 .p7b 授权文件"});
                let Some(data) = path.and_then(|p| fs::read(p).ok()) else {
                    if selected.is_some() {
                        return Err("无法读取授权文件");
                    }
                    return Ok(pick);
                };
                if let Some(name) = app.as_deref() {
                    if !matches_app(&data, name, &key) {
                        if selected.is_none() {
                            return Ok(pick);
                        }
                        return Err("授权文件验签失败，或包名、签名证书不匹配");
                    }
                }
                if let Err(e) = sign_hap(input, temp.path(), key, data.clone()) {
                    if selected.is_none() {
                        return Ok(pick);
                    }
                    return Err(e);
                }
                if let Some(dest) = cache {
                    if let Some(parent) = dest.parent() {
                        if let Ok(mut file) = NamedTempFile::new_in(parent) {
                            if file.write_all(&data).is_ok() {
                                let _ = file.persist(dest);
                            }
                        }
                    }
                }
            }
        }
        _ => return Err("不支持的操作"),
    }
    temp.flush().map_err(|_| "写入失败")?;
    temp.persist_noclobber(&output)
        .map_err(|_| "无法保存副本，请检查文件名和目录权限")?;
    Ok(json!({"ok":true,"path":output}))
}

#[no_mangle]
pub extern "C" fn fh_package_job(args: *const c_char) -> *mut c_char {
    if args.is_null() {
        return super::err("Missing request");
    }
    let result = serde_json::from_slice(unsafe { CStr::from_ptr(args) }.to_bytes())
        .map_err(|_| "参数无效")
        .and_then(|args| process(&args));
    ret_json(
        result
            .unwrap_or_else(|e| json!({"ok":false,"message":e}))
            .to_string(),
    )
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn replacement_keeps_original_and_refuses_overwrite() {
        use std::io::Read;
        let dir = tempfile::tempdir().unwrap();
        let input = dir.path().join("test.hap");
        let replacement = dir.path().join("value.txt");
        fs::write(&replacement, "after").unwrap();
        let mut writer = zip::ZipWriter::new(File::create(&input).unwrap());
        writer
            .start_file("res/test", zip::write::SimpleFileOptions::default())
            .unwrap();
        writer.write_all(b"before").unwrap();
        writer.finish().unwrap();
        let original = fs::read(&input).unwrap();
        let request = json!({"operation":"replace","input":input,"member":"res/test","replacement":replacement});
        let result = process(&request).unwrap();
        let mut package =
            zip::ZipArchive::new(File::open(result["path"].as_str().unwrap()).unwrap()).unwrap();
        let mut text = String::new();
        package
            .by_name("res/test")
            .unwrap()
            .read_to_string(&mut text)
            .unwrap();
        assert_eq!(text, "after");
        assert!(process(&request).is_err());
        assert_eq!(fs::read(input).unwrap(), original);
    }

    #[test]
    #[ignore = "Requires temporary signing fixtures in FH_TEST_DIR"]
    fn sign_and_verify_fixtures() {
        let base = std::path::PathBuf::from(std::env::var_os("FH_TEST_DIR").unwrap());
        let mut key =
            json!({"filePath":base.join("sample.jks"),"alias":"test","storePassword":"wrong"});
        assert!(load_key(&key).is_err());
        key["storePassword"] = json!("temporary");
        for package in ["sample.apk", "sample.hap"] {
            let input = base.join(package);
            let original = fs::read(&input).unwrap();
            let result = process(&json!({"operation":"sign","input":input,"key":key}));
            assert!(result.is_ok(), "{package}: {result:?}");
            assert_eq!(fs::read(input).unwrap(), original);
        }
    }

    #[test]
    #[ignore = "Requires sample.jks and signed demo.quick profile in FH_TEST_DIR"]
    fn quick_sign_reuses_only_matching_profile() {
        let base = std::path::PathBuf::from(std::env::var_os("FH_TEST_DIR").unwrap());
        let dir = tempfile::tempdir().unwrap();
        let input = dir.path().join("demo.hap");
        let make = |name: &str| {
            let mut zip = zip::ZipWriter::new(File::create(&input).unwrap());
            zip.start_file("module.json", zip::write::SimpleFileOptions::default())
                .unwrap();
            zip.write_all(json!({"app":{"bundleName":name}}).to_string().as_bytes())
                .unwrap();
            zip.finish().unwrap();
        };
        let original = base.join("sample.p7b");
        let bytes = fs::read(&original).unwrap();
        let mut manage =
            json!({"operation":"importProfile","profileDir":dir.path(),"profilePath":original});
        let listed = process(&manage).unwrap();
        assert_eq!(listed["items"][0]["app"], "demo.quick");
        let id = listed["items"][0]["id"].clone();
        assert!(process(&manage).is_err());
        manage["member"] = json!(format!("fh-{}.p7b", "0".repeat(64)));
        assert!(process(&manage).is_err());
        manage["member"] = id.clone();
        assert_eq!(process(&manage).unwrap()["items"][0]["id"], id);
        manage["operation"] = json!("deleteProfile");
        manage["member"] = json!("../sample.p7b");
        assert!(process(&manage).is_err());
        manage["member"] = id;
        assert_eq!(process(&manage).unwrap()["items"], json!([]));
        assert_eq!(fs::read(original).unwrap(), bytes);
        make("demo.quick");
        let mut args = json!({"operation":"sign","input":input,"profileDir":dir.path(),"key":{"filePath":base.join("sample.jks"),"alias":"test","storePassword":"temporary"}});
        assert_eq!(process(&args).unwrap()["pickProfile"], true);
        args["profilePath"] = json!(base.join("sample.p7b"));
        assert_eq!(process(&args).unwrap()["ok"], true);
        args["profilePath"] = Value::Null;
        assert!(process(&args).unwrap()["path"]
            .as_str()
            .unwrap()
            .ends_with("demo_signed_2.hap"));
        args["input"] = json!(dir.path().join("demo_unsigned.hap"));
        fs::copy(&input, dir.path().join("demo_unsigned.hap")).unwrap();
        assert_eq!(process(&args).unwrap()["ok"], true);
        args["input"] = json!(input);
        make("other.app");
        assert_eq!(process(&args).unwrap()["pickProfile"], true);
        args["profilePath"] = json!(base.join("sample.p7b"));
        assert!(process(&args).is_err());
    }
}
