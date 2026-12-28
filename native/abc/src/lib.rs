//! 方舟字节码（.abc）反编译核心：erek-abc（Apache-2.0，纯 Safe Rust）。
//! 与鸿蒙端 fh_apk_rs 共用同一套解析逻辑；此 crate 经 JNI 供 Android / Desktop 加载。
use jni::objects::{JObject, JString};
use jni::sys::jstring;
use jni::JNIEnv;

fn jesc(s: &str) -> String {
    let mut out = String::with_capacity(s.len());
    for c in s.chars() {
        match c {
            '"' => out.push_str("\\\""),
            '\\' => out.push_str("\\\\"),
            '\n' => out.push_str("\\n"),
            '\r' => out.push_str("\\r"),
            '\t' => out.push_str("\\t"),
            c if (c as u32) < 0x20 => out.push_str(&format!("\\u{:04x}", c as u32)),
            c => out.push(c),
        }
    }
    out
}

fn err(msg: &str) -> String {
    format!("{{\"ok\":false,\"message\":\"{}\"}}", jesc(msg))
}

fn abc_methods(path: &str, filter: &str) -> String {
    let bytes = match std::fs::read(path) {
        Ok(b) => b,
        Err(e) => return err(&format!("read file: {}", e)),
    };
    let arc: std::sync::Arc<[u8]> = std::sync::Arc::from(bytes.as_slice());
    let file = match erek_abc::decode_lazy(arc) {
        Ok(f) => f,
        Err(e) => return err(&format!("abc decode: {}", e)),
    };
    let f = filter.trim().to_lowercase();
    const MAX: usize = 240;
    let mut items = Vec::new();
    let mut truncated = false;
    'outer: for (_, cls) in &file.classes {
        let desc = file.strings.resolve(cls.descriptor).unwrap_or("");
        for m in &cls.methods {
            let name = file.strings.resolve(m.name).unwrap_or("");
            if !f.is_empty() && !desc.to_lowercase().contains(&f) && !name.to_lowercase().contains(&f) {
                continue;
            }
            let (code_off, code_len, insns) = match &m.body {
                Some(body) => match &body.code {
                    erek_abc::MethodCode::Span(span) => (span.offset, span.len, span.insn_count),
                    _ => (0, 0, body.insn_count() as u32),
                },
                None => (0, 0, 0),
            };
            items.push(format!(
                "{{\"name\":\"{}\",\"descriptor\":\"{}\",\"itemOff\":{},\"codeOff\":{},\"codeLen\":{},\"insns\":{}}}",
                jesc(name), jesc(desc), m.offset, code_off, code_len, insns
            ));
            if items.len() >= MAX {
                truncated = true;
                break 'outer;
            }
        }
    }
    format!(
        "{{\"ok\":true,\"count\":{},\"truncated\":{},\"methods\":[{}]}}",
        items.len(), truncated, items.join(",")
    )
}

fn abc_patch(path: &str, patches: &str, out_path: &str) -> String {
    let mut buf = match std::fs::read(path) {
        Ok(b) => b,
        Err(e) => return err(&format!("read file: {}", e)),
    };
    if buf.len() < 16 {
        return err("abc file too small");
    }
    let mut applied = 0usize;
    for pair in patches.split(',') {
        let pair = pair.trim();
        if pair.is_empty() { continue; }
        let mut kv = pair.split('=');
        let off: usize = match kv.next().and_then(|s| s.trim().parse().ok()) {
            Some(v) => v,
            None => return err(&format!("bad patch offset: {}", pair)),
        };
        let val: u32 = match kv.next().and_then(|s| s.trim().parse().ok()) {
            Some(v) => v,
            None => return err(&format!("bad patch byte: {}", pair)),
        };
        if val > 255 || off < 12 || off >= buf.len() {
            return err(&format!("patch out of range: {}", pair));
        }
        buf[off] = val as u8;
        applied += 1;
    }
    let checksum = erek_abc::adler32_abc(&buf[12..]);
    buf[8..12].copy_from_slice(&checksum.to_le_bytes());
    let dest = if out_path.is_empty() { path } else { out_path };
    if let Err(e) = std::fs::write(dest, &buf) {
        return err(&format!("write abc: {}", e));
    }
    format!(
        "{{\"ok\":true,\"bytes\":{},\"patched\":{},\"checksum\":\"0x{:08x}\"}}",
        buf.len(), applied, checksum
    )
}

fn abc_info(path: &str) -> String {
    let bytes = match std::fs::read(path) {
        Ok(b) => b,
        Err(e) => return err(&format!("read file: {}", e)),
    };
    let file = match erek_abc::decode(&bytes) {
        Ok(f) => f,
        Err(e) => return err(&format!("abc decode: {}", e)),
    };
    let mut classes = Vec::new();
    for (_, cls) in &file.classes {
        let desc = file.strings.resolve(cls.descriptor).unwrap_or("");
        let name = file.strings.resolve(cls.name).unwrap_or("");
        let methods: Vec<String> = cls
            .methods
            .iter()
            .map(|m| file.strings.resolve(m.name).unwrap_or("").to_string())
            .collect();
        classes.push(format!(
            "{{\"descriptor\":\"{}\",\"name\":\"{}\",\"methods\":{},\"fields\":{},\"methodNames\":[{}]}}",
            jesc(desc),
            jesc(name),
            cls.methods.len(),
            cls.fields.len(),
            methods
                .iter()
                .map(|n| format!("\"{}\"", jesc(n)))
                .collect::<Vec<_>>()
                .join(",")
        ));
    }
    format!(
        "{{\"ok\":true,\"version\":\"{}\",\"classes\":[{}],\"classCount\":{},\"literalArrays\":{}}}",
        jesc(&format!("{:?}", file.version)),
        classes.join(","),
        classes.len(),
        file.literal_arrays.len(),
    )
}

/// 从完整 pandasm 文本中按 filter 抽取方法块；filter 为空时返回方法签名清单。
fn abc_filter_blocks(pa: &[u8], filter: &str) -> (String, usize, bool) {
    const MAX_OUT: usize = 1_200_000;
    const MAX_BLOCKS: usize = 120;
    const MAX_SINGLE: usize = 300_000;
    const MAX_SIGS: usize = 240;

    let text = String::from_utf8_lossy(pa);
    let filter = filter.trim();
    let mut out = String::new();
    let mut sigs: Vec<String> = Vec::new();
    let mut matched = 0usize;
    let mut truncated = false;
    let mut cur_sig: Option<String> = None;
    let mut cur_block = String::new();

    let flush = |sig: &str, block: &str, filter: &str, out: &mut String,
                 sigs: &mut Vec<String>, matched: &mut usize, truncated: &mut bool| {
        if filter.is_empty() {
            if sigs.len() >= MAX_SIGS {
                *truncated = true;
                return;
            }
            sigs.push(sig.to_string());
        } else if sig.contains(filter) {
            *matched += 1;
            if *matched > MAX_BLOCKS || out.len() + block.len().min(MAX_SINGLE) > MAX_OUT {
                *truncated = true;
                return;
            }
            let take = block.len().min(MAX_SINGLE);
            out.push_str(&block[..take]);
            out.push('\n');
            if take < block.len() {
                *truncated = true;
            }
        }
    };

    for line in text.lines() {
        if line.starts_with(".function ") {
            if let Some(sig) = cur_sig.take() {
                flush(&sig, &cur_block, filter, &mut out, &mut sigs, &mut matched, &mut truncated);
                if truncated { break; }
            }
            cur_sig = Some(line.to_string());
            cur_block.clear();
            cur_block.push_str(line);
            cur_block.push('\n');
        } else if cur_sig.is_some() && cur_block.len() < MAX_SINGLE + 4096 {
            cur_block.push_str(line);
            cur_block.push('\n');
        }
    }
    if !truncated {
        if let Some(sig) = cur_sig.take() {
            flush(&sig, &cur_block, filter, &mut out, &mut sigs, &mut matched, &mut truncated);
        }
    }
    if filter.is_empty() {
        (sigs.join("\n"), sigs.len(), truncated)
    } else {
        (out, matched, truncated)
    }
}

fn abc_disasm(path: &str, filter: &str) -> String {
    let bytes = match std::fs::read(path) {
        Ok(b) => b,
        Err(e) => return err(&format!("read file: {}", e)),
    };
    let file = match erek_abc::decode(&bytes) {
        Ok(f) => f,
        Err(e) => return err(&format!("abc decode: {}", e)),
    };
    let pa = erek_abc::pandasm::emit_file(&file, "modules.abc");
    let (text, matched, truncated) = abc_filter_blocks(&pa, filter);
    format!(
        "{{\"ok\":true,\"text\":\"{}\",\"matched\":{},\"truncated\":{}}}",
        jesc(&text), matched, truncated
    )
}

fn abc_export(path: &str, out_path: &str) -> String {
    let bytes = match std::fs::read(path) {
        Ok(b) => b,
        Err(e) => return err(&format!("read file: {}", e)),
    };
    let file = match erek_abc::decode(&bytes) {
        Ok(f) => f,
        Err(e) => return err(&format!("abc decode: {}", e)),
    };
    let pa = erek_abc::pandasm::emit_file(&file, "modules.abc");
    let len = pa.len();
    if let Err(e) = std::fs::write(out_path, &pa) {
        return err(&format!("write pa: {}", e));
    }
    format!("{{\"ok\":true,\"bytes\":{}}}", len)
}

fn abc_assemble(pa_path: &str, out_path: &str) -> String {
    let pa = match std::fs::read(pa_path) {
        Ok(b) => b,
        Err(e) => return err(&format!("read pandasm file: {}", e)),
    };
    let file = match erek_abc::pandasm::parse_file(&pa) {
        Ok(f) => f,
        Err(e) => return err(&format!("pandasm parse: {}", e)),
    };
    let bytes = match erek_abc::encode(&file) {
        Ok(b) => b,
        Err(e) => return err(&format!("abc encode: {}", e)),
    };
    let len = bytes.len();
    if let Err(e) = std::fs::write(out_path, &bytes) {
        return err(&format!("write abc: {}", e));
    }
    format!("{{\"ok\":true,\"bytes\":{}}}", len)
}

fn to_jstring(env: &mut JNIEnv, s: String) -> jstring {
    match env.new_string(s) {
        Ok(v) => v.into_raw(),
        Err(_) => std::ptr::null_mut(),
    }
}

fn get_arg(env: &mut JNIEnv, value: &JString) -> String {
    env.get_string(value)
        .map(|s| s.into())
        .unwrap_or_default()
}

#[no_mangle]
pub extern "system" fn Java_zhiqiu_app_fileharbor_core_abc_RustAbc_abcInfo(
    mut env: JNIEnv,
    _receiver: JObject,
    path: JString,
) -> jstring {
    let p = get_arg(&mut env, &path);
    to_jstring(&mut env, abc_info(&p))
}

#[no_mangle]
pub extern "system" fn Java_zhiqiu_app_fileharbor_core_abc_RustAbc_abcDisasm(
    mut env: JNIEnv,
    _receiver: JObject,
    path: JString,
    filter: JString,
) -> jstring {
    let p = get_arg(&mut env, &path);
    let f = get_arg(&mut env, &filter);
    to_jstring(&mut env, abc_disasm(&p, &f))
}

#[no_mangle]
pub extern "system" fn Java_zhiqiu_app_fileharbor_core_abc_RustAbc_abcMethods(
    mut env: JNIEnv,
    _receiver: JObject,
    path: JString,
    filter: JString,
) -> jstring {
    let p = get_arg(&mut env, &path);
    let f = get_arg(&mut env, &filter);
    to_jstring(&mut env, abc_methods(&p, &f))
}

#[no_mangle]
pub extern "system" fn Java_zhiqiu_app_fileharbor_core_abc_RustAbc_abcPatch(
    mut env: JNIEnv,
    _receiver: JObject,
    path: JString,
    patches: JString,
    out_path: JString,
) -> jstring {
    let p = get_arg(&mut env, &path);
    let patches = get_arg(&mut env, &patches);
    let out = get_arg(&mut env, &out_path);
    to_jstring(&mut env, abc_patch(&p, &patches, &out))
}

#[no_mangle]
pub extern "system" fn Java_zhiqiu_app_fileharbor_core_abc_RustAbc_abcExport(
    mut env: JNIEnv,
    _receiver: JObject,
    path: JString,
    out_path: JString,
) -> jstring {
    let p = get_arg(&mut env, &path);
    let out = get_arg(&mut env, &out_path);
    to_jstring(&mut env, abc_export(&p, &out))
}

#[no_mangle]
pub extern "system" fn Java_zhiqiu_app_fileharbor_core_abc_RustAbc_abcAssemble(
    mut env: JNIEnv,
    _receiver: JObject,
    pa_path: JString,
    out_path: JString,
) -> jstring {
    let pa = get_arg(&mut env, &pa_path);
    let out = get_arg(&mut env, &out_path);
    to_jstring(&mut env, abc_assemble(&pa, &out))
}
