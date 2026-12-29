//! One descriptor per request. Called by a N-API worker, never on the UI thread.
use super::*;
use droidsaw_dex::{classes::decompile_class, parser::DexFile};
use std::io::Write;

fn render(bytes: &[u8], descriptor: &str) -> Result<String, &'static str> {
    let dex = DexFile::parse(bytes, None).map_err(|_| "Invalid or unsupported DEX")?;
    let class = dex
        .class_defs
        .iter()
        .find(|c| dex.get_type_descriptor(c.class_idx).ok() == Some(descriptor))
        .ok_or("Class not found in DEX")?;
    let code = decompile_class(&dex, bytes, class);
    if code.trim().is_empty() {
        return Err("No Java source generated");
    }
    // Keep the viewer's 1 MiB read limit explicit. Never present a truncated class.
    if code.len() > 1024 * 1024 {
        return Err("Java source exceeds 1 MiB");
    }
    Ok(code)
}

#[no_mangle]
pub extern "C" fn fh_dex_java(
    path: *const c_char,
    descriptor: *const c_char,
    output: *const c_char,
) -> *mut c_char {
    if descriptor.is_null() || output.is_null() {
        return err("Missing Java preview parameters");
    }
    let Ok(name) = unsafe { CStr::from_ptr(descriptor) }.to_str() else {
        return err("Invalid descriptor");
    };
    let Ok(dest) = unsafe { CStr::from_ptr(output) }.to_str() else {
        return err("Invalid preview path");
    };
    let Some(bytes) = read_file(path) else {
        return err("Cannot read DEX");
    };
    let code = match render(&bytes, name) {
        Ok(code) => code,
        Err(reason) => return err(reason),
    };
    let Ok(mut file) = std::fs::File::create_new(dest) else {
        return err("Cannot create Java preview");
    };
    if file.write_all(code.as_bytes()).is_err() {
        let _ = std::fs::remove_file(dest);
        return err("Cannot write Java preview");
    }
    ret_json(r#"{"ok":true}"#.to_string())
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn invalid_dex_is_rejected() {
        assert!(render(b"invalid", "LExample;").is_err());
    }

    #[test]
    fn renders_method_body_and_rejects_missing_class() {
        // Compiled with javac --release 8 and Android build-tools d8.
        let dex = include_bytes!("../tests/fixtures/Calculator.dex").as_slice();
        let source = render(dex, "Ldemo/Calculator;").unwrap();
        for expected in ["class Calculator", "int add(", "return ", "+"] {
            assert!(source.contains(expected), "{source}");
        }
        assert!(render(dex, "Ldemo/Missing;").is_err());
    }
}

#[cfg(feature = "smali")]
pub(super) fn from_smali(
    input: &std::path::Path,
    output: &std::path::Path,
) -> Result<(), &'static str> {
    let source = std::fs::read_to_string(input).map_err(|_| "无法读取 Smali 文件")?;
    let class = smali::types::SmaliClass::from_smali(&source).map_err(|_| "Smali 语法错误")?;
    let dex = smali::dex::builder::build_dex_file_bytes(&[class]).map_err(|_| "Smali 汇编失败")?;
    let parsed = DexFile::parse(&dex, None).map_err(|_| "汇编结果不是有效 DEX")?;
    let class = parsed.class_defs.first().ok_or("Smali 未包含类")?;
    let descriptor = parsed
        .get_type_descriptor(class.class_idx)
        .map_err(|_| "类名无效")?;
    let code = render(&dex, descriptor)?;
    let mut file = std::fs::File::create_new(output).map_err(|_| "无法创建预览文件")?;
    if file.write_all(code.as_bytes()).is_err() {
        let _ = std::fs::remove_file(output);
        return Err("无法保存预览");
    }
    Ok(())
}

#[cfg(all(test, feature = "smali"))]
#[test]
fn smali_addition() {
    let dir = tempfile::tempdir().unwrap();
    let input = dir.path().join("Calculator.smali");
    let output = dir.path().join("Calculator.java");
    std::fs::write(&input, include_str!("../tests/fixtures/Calculator.smali")).unwrap();
    from_smali(&input, &output).unwrap();
    let text = std::fs::read_to_string(output).unwrap();
    assert!(
        text.contains("add(") && text.contains('+') && text.contains("return "),
        "{text}"
    );
}
