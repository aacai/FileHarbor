use super::*;
use apkscope::{manifest::value::NoTable, res::value::ResId, Zip};

fn strings(table: &Arsc, id: u32) -> Vec<String> {
    let Some(pool) = table.strings() else {
        return Vec::new();
    };
    table
        .candidates(ResId(id))
        .filter_map(|(_, chunk, _)| {
            let value = chunk.entry(id as u16)?.ok()?.value()?;
            if value.data_type != 3 {
                return None;
            }
            Some(pool.get(value.data).ok()?.to_string())
        })
        .collect()
}

pub(super) fn metadata(out: &mut String, apk: &Apk, manifest: &Manifest, limits: &Limits) {
    if let Ok(Some(min)) = manifest.min_sdk(&NoTable) {
        let _ = write!(out, ",\"minSdk\":{}", min);
    }
    if let Ok(Some(target)) = manifest.target_sdk(&NoTable) {
        let _ = write!(out, ",\"targetSdk\":{}", target);
    }
    let permissions = manifest.uses_permissions().flatten().count();
    let _ = write!(out, ",\"permissions\":{}", permissions);
    let Ok(Some(app)) = manifest.application() else {
        return;
    };
    let Some(entry) = apk.resources_entry() else {
        return;
    };
    let mut scratch = Vec::new();
    let Ok(data) = apk.read(&entry, &mut scratch, limits) else {
        return;
    };
    let Ok(table) = Arsc::parse(&data.data, limits) else {
        return;
    };
    if let Some(label) = app.attribute(0x01010001) {
        let text = label
            .raw_value()
            .map(|v| v.to_string())
            .or_else(|| strings(&table, label.typed().data()).into_iter().next());
        if let Some(name) = text {
            let _ = write!(out, ",\"appName\":\"{}\"", jesc(&name));
        }
    }
    if let Some(icon) = app.attribute(0x01010002) {
        let candidates = strings(&table, icon.typed().data());
        let best = candidates
            .iter()
            .filter(|s| s.ends_with(".webp") || s.ends_with(".png") || s.ends_with(".jpg"))
            .filter_map(|name| {
                Some((
                    apk.zip().by_name(name.as_bytes())?.uncompressed_size(),
                    name,
                ))
            })
            .filter(|(size, _)| *size <= 2 << 20)
            .max_by_key(|(size, _)| *size);
        if let Some((_, path)) = best {
            let _ = write!(out, ",\"iconEntry\":\"{}\"", jesc(path));
        }
    }
}

// The caller supplies an exclusive output file, never a path derived from a ZIP member.
#[no_mangle]
pub extern "C" fn fh_extract_member(
    path: *const c_char,
    member: *const c_char,
    output: *const c_char,
) -> *mut c_char {
    use std::io::Write;
    if member.is_null() || output.is_null() {
        return err("missing path");
    }
    let name = unsafe { CStr::from_ptr(member) }.to_bytes();
    let Ok(dest) = unsafe { CStr::from_ptr(output) }.to_str() else {
        return err("invalid path");
    };
    let Some(bytes) = read_file(path) else {
        return err("read failed");
    };
    let limits = Limits::NONE.with_inflate_bytes(128 << 20);
    let Ok(zip) = Zip::parse(&bytes, &limits) else {
        return err("invalid archive");
    };
    let Some(entry) = zip.by_name(name) else {
        return err("entry not found");
    };
    if entry.uncompressed_size() > limits.inflate_bytes {
        return err("entry too large");
    }
    let mut scratch = Vec::new();
    let Ok(data) = zip.read(&entry, &mut scratch, &limits) else {
        return err("unsupported entry");
    };
    let Ok(mut file) = std::fs::File::create_new(dest) else {
        return err("cannot create file");
    };
    if file.write_all(&data.data).is_err() {
        let _ = std::fs::remove_file(dest);
        return err("write failed");
    }
    ret_json("{\"ok\":true}".to_owned())
}
