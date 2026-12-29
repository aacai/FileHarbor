//! FileHarbor HarmonyOS APK/DEX reader backed by apkscope (Apache-2.0, pure Rust).
//! C ABI returns JSON strings allocated by Rust; caller frees with fh_free_string.
mod overview;
mod java;
mod packages;
use apkscope::res::value::{StringStyle, write_aapt2};
use apkscope::{Apk, Arsc, Axml, Dex, Limits, Manifest, Platform, Signing};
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
    dex_info(path, true)
}

// The browser only needs descriptors. Decode members on class selection.
#[no_mangle]
pub extern "C" fn fh_dex_index(path: *const c_char) -> *mut c_char {
    dex_info(path, false)
}

fn dex_info(path: *const c_char, include_members: bool) -> *mut c_char {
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
        if !include_members {
            let _ = write!(out, "{{\"name\":\"{}\"}}", jesc(&name));
            continue;
        }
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

/// Disassembles one DEX class into baksmali-style smali text (asc-smali, Apache-2.0).
/// Returns JSON: {"ok":true,"text":"..."} or {"ok":false,"message":"..."}.
#[no_mangle]
pub extern "C" fn fh_dex_disasm_smali(
    path: *const c_char,
    descriptor: *const c_char,
) -> *mut c_char {
    let bytes = match read_file(path) {
        Some(b) => b,
        None => return err("read file failed"),
    };
    let desc = if descriptor.is_null() {
        ""
    } else {
        unsafe { CStr::from_ptr(descriptor) }
            .to_str()
            .unwrap_or("")
    };
    let dex = match asc_dex::Dex::parse(&bytes) {
        Ok(d) => d,
        Err(e) => return err(&format!("dex parse: {}", e)),
    };
    match asc_smali::disassemble_class(&dex, desc, asc_smali::Options::default()) {
        Ok(text) => ret_json(format!("{{\"ok\":true,\"text\":\"{}\"}}", jesc(&text))),
        Err(e) => err(&format!("smali disassemble: {}", e)),
    }
}

/// APK overview: package/version, dex entries, native libs, signing schemes.
#[no_mangle]
pub extern "C" fn fh_apk_info(path: *const c_char) -> *mut c_char {
    let bytes = match read_file(path) {
        Some(b) => b,
        None => return err("read file failed"),
    };
    let limits = Limits::NONE.with_inflate_bytes(128 << 20);
    let apk = match Apk::parse(&bytes, &limits) {
        Ok(a) => a,
        Err(e) => return err(&format!("apk parse: {}", e)),
    };
    if apk.manifest_entry().is_none() {
        return err("AndroidManifest.xml missing");
    }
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
        let _ = write!(out, "\"{}\"", jesc(&e.entry.name_str()));
    }
    out.push(']');
    let _ = write!(out, ",\"hasResources\":{}", apk.resources_entry().is_some());
    let mut valid_manifest = false;
    if let Some(me) = apk.manifest_entry() {
        let mut scratch = Vec::new();
        if let Ok(read) = apk.read(&me, &mut scratch, &limits) {
            if let Ok(axml) = Axml::parse(&read.data, &limits) {
                if let Ok(manifest) = Manifest::new(&axml) {
                    valid_manifest = true;
                    overview::metadata(&mut out, &apk, &manifest, &limits);
                    let pkg = manifest
                        .package()
                        .and_then(|a| a.raw_value().map(|s| s.to_string()))
                        .unwrap_or_default();
                    let vc = manifest
                        .version_code()
                        .map(|a| a.typed().data().to_string())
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
    if !valid_manifest {
        return err("Invalid AndroidManifest.xml");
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

/// Lists resources.arsc entries of an APK (or a bare .arsc file) as aapt2-style text.
/// Returns JSON: {"ok":true,"text":"..."} or {"ok":false,"message":"..."}.
#[no_mangle]
pub extern "C" fn fh_arsc_text(path: *const c_char) -> *mut c_char {
    let bytes = match read_file(path) {
        Some(b) => b,
        None => return err("read file failed"),
    };
    let limits = Limits::NONE;
    let mut scratch = Vec::new();
    let table: std::borrow::Cow<'_, [u8]> = if let Ok(apk) = Apk::parse(&bytes, &limits) {
        if let Some(me) = apk.resources_entry() {
            match apk.read(&me, &mut scratch, &limits) {
                Ok(read) => std::borrow::Cow::Owned(read.data.to_vec()),
                Err(e) => return err(&format!("read resources.arsc: {}", e)),
            }
        } else {
            return err("resources.arsc not found in apk");
        }
    } else {
        // 也支持直接传入裸 resources.arsc 文件
        std::borrow::Cow::Borrowed(bytes.as_slice())
    };
    let arsc = match Arsc::parse(&table, &limits) {
        Ok(a) => a,
        Err(e) => return err(&format!("arsc parse: {}", e)),
    };
    let pool = arsc.strings();
    let mut out = String::new();
    let mut count = 0usize;
    for pkg in arsc.packages() {
        let _ = writeln!(out, "Package id=0x{:02x} name={}", pkg.id(), pkg.name());
        let keys = pkg.key_strings();
        for chunk in pkg.types() {
            let tname = pkg
                .type_name(chunk.id())
                .map(|s| s.to_string())
                .unwrap_or_default();
            let mut qual = String::new();
            let _ = chunk.config().config().write_qualifiers(&mut qual);
            let _ = writeln!(out, "  type {} ({}) config {}", tname, chunk.id(), qual);
            for (index, entry) in chunk.entries() {
                let entry = match entry {
                    Ok(e) => e,
                    Err(_) => continue,
                };
                let id = (pkg.id() << 24) | (u32::from(chunk.id()) << 16) | u32::from(index);
                let key = keys
                    .and_then(|p| p.get(entry.key()).ok())
                    .map(|s| s.to_string())
                    .unwrap_or_default();
                let value = match entry.value() {
                    Some(ev) => {
                        let mut v = String::new();
                        if let Some(p) = pool {
                            let _ = write_aapt2(&mut v, ev.data_type, ev.data, p, StringStyle::Aapt2);
                        } else {
                            let _ = write_aapt2(&mut v, ev.data_type, ev.data, &apkscope::res::pool::StringPool::empty(), StringStyle::Aapt2);
                        }
                        v
                    }
                    None => "<map>".to_string(),
                };
                let _ = writeln!(out, "    0x{id:08x} {tname}/{key} = {value}");
                count += 1;
                if count >= 4000 {
                    let _ = writeln!(out, "… 仅显示前 {count} 条资源");
                    return ret_json(format!("{{\"ok\":true,\"text\":\"{}\"}}", jesc(&out)));
                }
            }
        }
    }
    ret_json(format!("{{\"ok\":true,\"text\":\"{}\"}}", jesc(&out)))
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

/// Returns JSON list of methods with their original file offsets (codeOff/codeLen) for hex patch navigation.
/// filter matches descriptor or name; empty returns first 240 methods.
#[no_mangle]
pub extern "C" fn fh_abc_methods(
    path: *const c_char,
    filter: *const c_char,
) -> *mut c_char {
    let bytes = match read_file(path) {
        Some(b) => b,
        None => return err("read file failed"),
    };
    let arc: std::sync::Arc<[u8]> = std::sync::Arc::from(bytes.as_slice());
    let file = match erek_abc::decode_lazy(arc) {
        Ok(f) => f,
        Err(e) => return err(&format!("abc decode: {}", e)),
    };
    let filter = if filter.is_null() {
        ""
    } else {
        unsafe { CStr::from_ptr(filter) }.to_str().unwrap_or("")
    };
    let filter = filter.trim().to_lowercase();
    const MAX: usize = 240;
    let mut items = Vec::new();
    let mut truncated = false;
    'outer: for (_, cls) in &file.classes {
        let desc = file.strings.resolve(cls.descriptor).unwrap_or("");
        for m in &cls.methods {
            let name = file.strings.resolve(m.name).unwrap_or("");
            if !filter.is_empty() && !desc.to_lowercase().contains(&filter) && !name.to_lowercase().contains(&filter) {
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
    ret_json(format!(
        "{{\"ok\":true,\"count\":{},\"truncated\":{},\"methods\":[{}]}}",
        items.len(), truncated, items.join(",")
    ))
}

/// Applies byte-level patches to an .abc file, recalculates the header Adler-32 checksum,
/// and writes to out_path (or back to path if out_path is empty). Only patched bytes and
/// the 4-byte checksum change; all other bytes stay byte-identical.
/// patches format: "offset=byte,offset=byte,..." (decimal).
#[no_mangle]
pub extern "C" fn fh_abc_patch(
    path: *const c_char,
    patches: *const c_char,
    out_path: *const c_char,
) -> *mut c_char {
    let src = if path.is_null() {
        ""
    } else {
        unsafe { CStr::from_ptr(path) }.to_str().unwrap_or("")
    };
    let mut buf = match std::fs::read(src) {
        Ok(b) => b,
        Err(e) => return err(&format!("read file: {}", e)),
    };
    if buf.len() < 16 {
        return err("abc file too small");
    }
    let patches_str = if patches.is_null() {
        ""
    } else {
        unsafe { CStr::from_ptr(patches) }.to_str().unwrap_or("")
    };
    let mut applied = 0usize;
    for pair in patches_str.split(',') {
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
    let dest = if out_path.is_null() {
        ""
    } else {
        unsafe { CStr::from_ptr(out_path) }.to_str().unwrap_or("")
    };
    let dest = if dest.is_empty() { src } else { dest };
    if let Err(e) = std::fs::write(dest, &buf) {
        return err(&format!("write abc: {}", e));
    }
    ret_json(format!(
        "{{\"ok\":true,\"bytes\":{},\"patched\":{},\"checksum\":\"0x{:08x}\"}}",
        buf.len(), applied, checksum
    ))
}

/// Returns JSON summary of an ArkCompiler .abc file: version, classes (descriptor/name/methods/fields), literal arrays.
#[no_mangle]
pub extern "C" fn fh_abc_info(path: *const c_char) -> *mut c_char {
    let bytes = match read_file(path) {
        Some(b) => b,
        None => return err("read file failed"),
    };
    let file = match erek_abc::decode(&bytes) {
        Ok(f) => f,
        Err(e) => return err(&format!("abc decode: {}", e)),
    };
    let mut classes = Vec::new();
    for (_, cls) in &file.classes {
        let desc = file.strings.resolve(cls.descriptor).unwrap_or("");
        let name = file.strings.resolve(cls.name).unwrap_or("");
        let methods: Vec<String> = cls.methods.iter()
            .map(|m| file.strings.resolve(m.name).unwrap_or("").to_string())
            .collect();
        classes.push(format!(
            "{{\"descriptor\":\"{}\",\"name\":\"{}\",\"methods\":{},\"fields\":{},\"methodNames\":[{}]}}",
            jesc(desc), jesc(name), cls.methods.len(), cls.fields.len(),
            methods.iter().map(|n| format!("\"{}\"", jesc(n))).collect::<Vec<_>>().join(",")
        ));
    }
    ret_json(format!(
        "{{\"ok\":true,\"version\":\"{}\",\"classes\":{},\"classCount\":{},\"literalArrays\":{}}}",
        jesc(&format!("{:?}", file.version)),
        format!("[{}]", classes.join(",")),
        classes.len(),
        file.literal_arrays.len(),
    ))
}

/// 从完整 pandasm 文本中按 filter 抽取方法块；filter 为空时返回方法签名清单。
/// 返回 (文本, 命中数, 是否截断)。单块/总量有上限，避免把 19MB 全量文本塞进 JSON。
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

    let flush = |sig: &str,
                 block: &str,
                 filter: &str,
                 out: &mut String,
                 sigs: &mut Vec<String>,
                 matched: &mut usize,
                 truncated: &mut bool| {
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
                if truncated {
                    break;
                }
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

/// 返回 .abc 的 pandasm 片段：filter 为空给方法签名清单，非空给命中方法块。
/// 完整 .pa 请用 fh_abc_export 导出到文件。
#[no_mangle]
pub extern "C" fn fh_abc_disasm(
    path: *const c_char,
    filter: *const c_char,
) -> *mut c_char {
    let bytes = match read_file(path) {
        Some(b) => b,
        None => return err("read file failed"),
    };
    let file = match erek_abc::decode(&bytes) {
        Ok(f) => f,
        Err(e) => return err(&format!("abc decode: {}", e)),
    };
    let pa = erek_abc::pandasm::emit_file(&file, "modules.abc");
    let filter = if filter.is_null() {
        ""
    } else {
        unsafe { CStr::from_ptr(filter) }.to_str().unwrap_or("")
    };
    let (text, matched, truncated) = abc_filter_blocks(&pa, filter);
    ret_json(format!(
        "{{\"ok\":true,\"text\":\"{}\",\"matched\":{},\"truncated\":{}}}",
        jesc(&text), matched, truncated
    ))
}

/// 全量导出 ark_disasm 兼容 pandasm (.pa) 到 out_path（不经 JSON，适合大文件）。
#[no_mangle]
pub extern "C" fn fh_abc_export(
    path: *const c_char,
    out_path: *const c_char,
) -> *mut c_char {
    let bytes = match read_file(path) {
        Some(b) => b,
        None => return err("read file failed"),
    };
    let out = match unsafe { CStr::from_ptr(out_path) }.to_str() {
        Ok(s) => s,
        Err(_) => return err("output path is not valid UTF-8"),
    };
    let file = match erek_abc::decode(&bytes) {
        Ok(f) => f,
        Err(e) => return err(&format!("abc decode: {}", e)),
    };
    let pa = erek_abc::pandasm::emit_file(&file, "modules.abc");
    let len = pa.len();
    if let Err(e) = std::fs::write(out, &pa) {
        return err(&format!("write pa: {}", e));
    }
    ret_json(format!("{{\"ok\":true,\"bytes\":{}}}", len))
}

/// 从完整 pandasm (.pa) 文件回汇编为 .abc 并写入 out_path。
#[no_mangle]
pub extern "C" fn fh_abc_assemble(
    pa_path: *const c_char,
    out_path: *const c_char,
) -> *mut c_char {
    let pa = match read_file(pa_path) {
        Some(b) => b,
        None => return err("read pandasm file failed"),
    };
    let path = match unsafe { CStr::from_ptr(out_path) }.to_str() {
        Ok(s) => s,
        Err(_) => return err("output path is not valid UTF-8"),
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
    if let Err(e) = std::fs::write(path, &bytes) {
        return err(&format!("write abc: {}", e));
    }
    ret_json(format!("{{\"ok\":true,\"bytes\":{}}}", len))
}

#[no_mangle]
pub extern "C" fn fh_free_string(ptr: *mut c_char) {
    if !ptr.is_null() {
        unsafe {
            drop(CString::from_raw(ptr));
        }
    }
}
