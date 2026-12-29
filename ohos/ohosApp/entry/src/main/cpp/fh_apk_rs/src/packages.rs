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

fn sign_hap(input: &Path, out: &Path, mut key: SigningKey, profile: &Path) -> Job<()> {
    let algorithm = if rsa::RsaPrivateKey::from_pkcs8_der(&key.private_key_der).is_ok() {
        SigningAlgorithm::RsaPssSha256
    } else if p384::ecdsa::SigningKey::from_pkcs8_der(&key.private_key_der).is_ok() {
        SigningAlgorithm::EcdsaSha384
    } else {
        SigningAlgorithm::EcdsaSha256
    };
    let profile = fs::read(profile).map_err(|_| "请在包旁放置同名的已签名 .p7b 授权文件")?;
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
    let output = input.with_file_name(format!("{stem}_{suffix}.{ext}"));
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
                sign_hap(input, temp.path(), key, &input.with_extension("p7b"))?;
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
}
