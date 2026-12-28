//! FileHarbor HarmonyOS APK/DEX reader backed by apkscope (Apache-2.0, pure Rust).
//! C ABI returns JSON strings allocated by Rust; caller frees with fh_free_string.
use apkscope::{Apk, Axml, Dex, Limits, Manifest, Platform, Signing};
use std::ffi::{CStr, CString, c_char};
use std::fmt::Write as _;

fn ret_json(s: String) -> *mut c_char {
    CString::new(s.replace('\0', ""))
        .map(|c| c.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

fn read_file(path: *const c_char) -> Option<Vec<u8>> {
    if path.is_null() {
        return None;
    }
    let s = unsafe { CStr::from_ptr(path) }.to_str().ok()?;
    std::fs::read(s).ok()
}

fn err(msg: &str) -> *mut c_char {
    ret_json(format!(
        "{{\"ok\":false,\"message\":\"{}\"}}",
        msg.replace('\\', "\\\\").replace('"', "\\\"")
    ))
}

fn jesc(s: &str) -> String {
    s.replace('\\', "\\\\")
        .replace('"', "\\\"")
        .replace('\n', "\\n")
        .replace('\r', "\\r")
}

fn dex_str(dex: &Dex<'_>, idx: apkscope::dex::ids::StringIdx) -> String {
    dex.string(idx)
        .map(|s| String::from_utf8_lossy(s.raw()).into_owned())
        .unwrap_or_default()
}

fn type_str(dex: &Dex<'_>, idx: apkscope::dex::ids::TypeIdx) -> String {
    dex.type_descriptor(idx)
        .map(|s| String::from_utf8_lossy(s.raw()).into_owned())
        .unwrap_or_default()
}

/// DEX summary + full class/member tree as JSON.
#[no_mangle]
pub extern "C" fn fh_dex_info(path: *const c_char) -> *mut c_char {
    let bytes = match read_file(path) {
        Some(b) => b,
        None => return err("read file failed"),
    };
    let dex = match Dex::parse(&bytes) {
        Ok(d) => d,
        Err(e) => return err(&format!("dex parse: {}", e)),
    };
    let mut out = String::new();
    let _ = write!(
        out,
        "{{\"ok\":true,\"version\":{},\"strings\":{},\"types\":{},\"fields\":{},\"methods\":{},\"classes\":{},\"items\":[",
        dex.version().number(),
        dex.strings().len(),
        dex.types().len(),
        dex.fields().len(),
        dex.methods().len(),
        dex.class_defs().len()
    );
    for (i, cls) in dex.classes().enumerate() {
        if i > 0 {
            out.push(',');
        }
        let def = cls.def();
        let name = type_str(&dex, cls.type_idx());
        let sup = def
            .superclass_idx()
            .map(|t| type_str(&dex, t))
            .unwrap_or_default();
        let _ = write!(
            out,
            "{{\"name\":\"{}\",\"super\":\"{}\",\"access\":{},\"fields\":[",
            jesc(&name),
            jesc(&sup),
            def.access_flags()
        );
        if let Ok(Some(data)) = cls.data() {
            for (fi, f) in data.fields().enumerate() {
                let f = match f {
                    Ok(f) => f,
                    Err(_) => continue,
                };
                if fi > 0 {
                    out.push(',');
                }
                let (fname, ftype) = dex
                    .fields()
                    .get(f.index.as_usize())
                    .map(|x| (dex_str(&dex, x.name_idx()), type_str(&dex, x.type_idx())))
                    .unwrap_or_default();
                let _ = write!(
                    out,
                    "{{\"name\":\"{}\",\"type\":\"{}\",\"access\":{}}}",
                    jesc(&fname),
                    jesc(&ftype),
                    f.access_flags.0
                );
            }
            out.push_str("],\"methods\":[");
            let mut first = true;
            for m in data.methods() {
                let m = match m {
                    Ok(m) => m,
                    Err(_) => continue,
                };
                if !first {
                    out.push(',');
                }
                first = false;
                let (mname, proto) = dex
                    .methods()
                    .get(m.index.as_usize())
                    .map(|x| {
                        let p = dex
                            .protos()
                            .get(x.proto_idx().as_usize())
                            .map(|pp| dex_str(&dex, pp.shorty_idx()))
                            .unwrap_or_default();
                        (dex_str(&dex, x.name_idx()), p)
                    })
                    .unwrap_or_default();
                let _ = write!(
                    out,
                    "{{\"name\":\"{}\",\"proto\":\"{}\",\"access\":{},\"codeOff\":{}}}",
                    jesc(&mname),
                    jesc(&proto),
                    m.access_flags.0,
                    m.code_off
                );
            }
        } else {
            out.push_str("],\"methods\":[");
        }
        out.push_str("]}");
    }
    out.push_str("]}");
    ret_json(out)
}

/// Disassembles all methods of a class descriptor into dexdump-format text.
#[no_mangle]
pub extern "C" fn fh_dex_disasm(path: *const c_char, descriptor: *const c_char) -> *mut c_char {
    let bytes = match read_file(path) {
        Some(b) => b,
        None => return err("read file failed"),
    };
    let dex = match Dex::parse(&bytes) {
        Ok(d) => d,
        Err(e) => return err(&format!("dex parse: {}", e)),
    };
    let desc = if descriptor.is_null() {
        ""
    } else {
        unsafe { CStr::from_ptr(descriptor) }
            .to_str()
            .unwrap_or("")
    };
    let class = match dex.class_by_descriptor(desc.as_bytes()) {
        Some(c) => c,
        None => return err("class not found"),
    };
    let mut out = String::new();
    let _ = writeln!(out, "Class descriptor : {}", desc);
    let _ = writeln!(out, "Access flags     : 0x{:08x}", class.access_flags().0);
    if let Ok(Some(data)) = class.data() {
        for m in data.methods() {
            let m = match m {
                Ok(m) => m,
                Err(_) => continue,
            };
            let _ = writeln!(
                out,
                "\n  method #{} (access 0x{:08x}, code_off {})",
                m.index.get(),
                m.access_flags.0,
                m.code_off
            );
            if m.code_off == 0 {
                continue;
            }
            if let Ok(code) = dex.code_at(m.code_off) {
                for ins in code.instructions() {
                    match ins {
                        Ok(i) => {
                            let _ = i.write_dexdump(&dex, &mut out);
                            out.push('\n');
                        }
                        Err(e) => {
                            let _ = writeln!(out, "      ; decode error: {}", e);
                            break;
                        }
                    }
                }
            }
        }
    }
    ret_json(format!("{{\"ok\":true,\"text\":\"{}\"}}", jesc(&out)))
}

/// APK overview: package/version, dex entries, native libs, signing schemes.
#[no_mangle]
pub extern "C" fn fh_apk_info(path: *const c_char) -> *mut c_char {
    let bytes = match read_file(path) {
        Some(b) => b,
        None => return err("read file failed"),
    };
    let limits = Limits::NONE;
    let apk = match Apk::parse(&bytes, &limits) {
        Ok(a) => a,
        Err(e) => return err(&format!("apk parse: {}", e)),
    };
    let mut out = String::from("{\"ok\":true,\"dex\":[");
    for (i, e) in apk.dex_entries().enumerate() {
        if i > 0 {
            out.push(',');
        }
        let _ = write!(out, "\"{}\"", jesc(&e.name_str()));
    }
    out.push_str("],\"libs\":[");
    for (i, e) in apk.native_libraries().enumerate() {
        if i > 0 {
            out.push(',');
        }
        let _ = write!(out, "\"{}\"", jesc(&String::from_utf8_lossy(e.name)));
    }
    out.push(']');
    if let Some(me) = apk.manifest_entry() {
        let mut scratch = Vec::new();
        if let Ok(read) = apk.read(&me, &mut scratch, &limits) {
            if let Ok(axml) = Axml::parse(&read.data, &limits) {
                if let Ok(manifest) = Manifest::new(&axml) {
                    let pkg = manifest
                        .package()
                        .and_then(|a| a.raw_value().map(|s| s.to_string()))
                        .unwrap_or_default();
                    let vc = manifest
                        .version_code()
                        .and_then(|a| a.raw_value().map(|s| s.to_string()))
                        .unwrap_or_default();
                    let vn = manifest
                        .version_name()
                        .and_then(|a| a.raw_value().map(|s| s.to_string()))
                        .unwrap_or_default();
                    let _ = write!(
                        out,
                        ",\"package\":\"{}\",\"versionCode\":\"{}\",\"versionName\":\"{}\"",
                        jesc(&pkg),
                        jesc(&vc),
                        jesc(&vn)
                    );
                }
            }
        }
    }
    if let Ok(sign) = Signing::find(&bytes) {
        if let Ok(schemes) = sign.schemes() {
            let _ = write!(out, ",\"signSchemes\":{}", schemes);
        }
    }
    out.push('}');
    ret_json(out)
}

/// Decodes binary AndroidManifest.xml (AXML) to xmltree text.
#[no_mangle]
pub extern "C" fn fh_axml_text(path: *const c_char) -> *mut c_char {
    let bytes = match read_file(path) {
        Some(b) => b,
        None => return err("read file failed"),
    };
    match Axml::parse(&bytes, &Limits::NONE) {
        Ok(axml) => {
            let mut text = String::new();
            if let Err(e) = axml.write_xmltree(Platform::LATEST, &mut text) {
                return err(&format!("xmltree: {}", e));
            }
            ret_json(format!("{{\"ok\":true,\"text\":\"{}\"}}", jesc(&text)))
        }
        Err(e) => err(&format!("axml parse: {}", e)),
    }
}

/// Assembles smali text into a DEX file at out_path (backed by dexlib-oxide, Apache-2.0).
/// Returns JSON: {"ok":true,"bytes":N} or {"ok":false,"message":"..."}.
#[no_mangle]
pub extern "C" fn fh_smali_assemble(
    smali_text: *const c_char,
    out_path: *const c_char,
) -> *mut c_char {
    if smali_text.is_null() || out_path.is_null() {
        return err("smali text or output path is null");
    }
    let text = match unsafe { CStr::from_ptr(smali_text) }.to_str() {
        Ok(s) => s,
        Err(_) => return err("smali text is not valid UTF-8"),
    };
    let path = match unsafe { CStr::from_ptr(out_path) }.to_str() {
        Ok(s) => s,
        Err(_) => return err("output path is not valid UTF-8"),
    };
    match dexlib_oxide::smali::assemble_smali(text) {
        Ok(bytes) => {
            let len = bytes.len();
            if let Err(e) = std::fs::write(path, &bytes) {
                return err(&format!("write dex: {}", e));
            }
            ret_json(format!("{{\"ok\":true,\"bytes\":{}}}", len))
        }
        Err(e) => err(&format!("assemble: {}", e)),
    }
}

#[no_mangle]
pub extern "C" fn fh_free_string(ptr: *mut c_char) {
    if !ptr.is_null() {
        unsafe {
            drop(CString::from_raw(ptr));
        }
    }
}
