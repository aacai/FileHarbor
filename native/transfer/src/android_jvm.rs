use crate::WebDavTransfer;
use jni::objects::{JObject, JObjectArray, JString};
use jni::sys::{jboolean, jlong, jstring};
use jni::JNIEnv;
use std::fs::OpenOptions;
use std::path::Path;
use std::sync::OnceLock;

static WEB_DAV: OnceLock<WebDavTransfer> = OnceLock::new();

#[no_mangle]
pub extern "system" fn Java_zhiqiu_app_fileharbor_core_webdav_RustWebDav_transfer(
    mut env: JNIEnv,
    _receiver: JObject,
    upload: jboolean,
    url: JString,
    authorization: JString,
    path: JString,
) -> jlong {
    let result = (|| -> Result<u64, Box<dyn std::error::Error>> {
        let url: String = env.get_string(&url)?.into();
        let authorization = if authorization.is_null() {
            None
        } else {
            Some(String::from(env.get_string(&authorization)?))
        };
        let path: String = env.get_string(&path)?.into();
        let path = Path::new(&path);
        let client = WEB_DAV.get_or_init(WebDavTransfer::new);
        if upload != 0 {
            client.upload(&url, authorization.as_deref(), path)?;
            Ok(0)
        } else {
            let mut destination = OpenOptions::new().write(true).open(path)?;
            Ok(client.download(&url, authorization.as_deref(), &mut destination)?)
        }
    })();
    match result {
        Ok(bytes) => bytes as jlong,
        Err(error) => {
            let _ = env.throw_new("java/io/IOException", error.to_string());
            -1
        }
    }
}

#[no_mangle]
pub extern "system" fn Java_zhiqiu_app_fileharbor_core_ftp_RustFtp_transfer(
    mut env: JNIEnv,
    _receiver: JObject,
    upload: jboolean,
    host: JString,
    port: jni::sys::jint,
    username: JString,
    password: JString,
    remote: JString,
    local: JString,
    progress: JObject,
) -> jlong {
    let result = (|| -> Result<u64, Box<dyn std::error::Error>> {
        let host: String = env.get_string(&host)?.into();
        let username: String = env.get_string(&username)?.into();
        let password: String = env.get_string(&password)?.into();
        let remote: String = env.get_string(&remote)?.into();
        let local: String = env.get_string(&local)?.into();
        if remote.contains(['\r', '\n']) {
            return Err(std::io::Error::other("Invalid FTP command argument").into());
        }

        let mut ftp = connect_ftp(&host, u16::try_from(port)?, &username, &password)?;

        let bytes = if upload != 0 {
            let mut file = std::fs::File::open(local)?;
            let mut data = ftp.put_with_stream(remote)?;
            let bytes = copy_ftp(&mut env, &progress, &mut file, &mut data)?;
            data.finish()?;
            bytes
        } else {
            let mut file = OpenOptions::new().write(true).truncate(true).open(local)?;
            let mut data = ftp.retr_as_stream(remote)?;
            let bytes = copy_ftp(&mut env, &progress, &mut data, &mut file)?;
            data.finish()?;
            bytes
        };
        let _ = ftp.quit();
        Ok(bytes)
    })();
    match result {
        Ok(bytes) => bytes as jlong,
        Err(_) => {
            let _ = env.throw_new("java/io/IOException", "Rust FTP transfer failed");
            -1
        }
    }
}

fn connect_ftp(
    host: &str,
    port: u16,
    username: &str,
    password: &str,
) -> Result<suppaftp::FtpStream, Box<dyn std::error::Error>> {
    use std::net::{TcpStream, ToSocketAddrs};
    use std::time::Duration;
    use suppaftp::{types::FileType, FtpStream};

    if [username, password]
        .iter()
        .any(|value| value.contains(['\r', '\n']))
    {
        return Err(std::io::Error::other("Invalid FTP credentials").into());
    }
    let connect_timeout = Duration::from_secs(10);
    let io_timeout = Some(Duration::from_secs(30));
    let stream = (host, port)
        .to_socket_addrs()?
        .find_map(|address| TcpStream::connect_timeout(&address, connect_timeout).ok())
        .ok_or_else(|| std::io::Error::other("Could not connect to FTP server"))?;
    stream.set_read_timeout(io_timeout)?;
    stream.set_write_timeout(io_timeout)?;
    let control_peer = stream.peer_addr()?;
    let mut ftp =
        FtpStream::connect_with_stream(stream)?.passive_stream_builder(move |passive_address| {
            // The FTP server supplies the data port. Reuse the control peer's address.
            let address = std::net::SocketAddr::new(control_peer.ip(), passive_address.port());
            let stream = TcpStream::connect_timeout(&address, connect_timeout)
                .map_err(suppaftp::FtpError::ConnectionError)?;
            stream
                .set_read_timeout(io_timeout)
                .map_err(suppaftp::FtpError::ConnectionError)?;
            stream
                .set_write_timeout(io_timeout)
                .map_err(suppaftp::FtpError::ConnectionError)?;
            Ok(stream)
        });
    ftp.login(username, password)?;
    ftp.transfer_type(FileType::Binary)?;

    Ok(ftp)
}

fn copy_ftp(
    env: &mut JNIEnv,
    progress: &JObject,
    input: &mut impl std::io::Read,
    output: &mut impl std::io::Write,
) -> Result<u64, Box<dyn std::error::Error>> {
    if progress.is_null() {
        return Ok(std::io::copy(input, output)?);
    }
    let mut buffer = vec![0; 64 * 1024];
    let mut bytes = 0;
    let mut reported_at = std::time::Instant::now();
    loop {
        let count = input.read(&mut buffer)?;
        if count == 0 {
            return Ok(bytes);
        }
        output.write_all(&buffer[..count])?;
        bytes += count as u64;
        if reported_at.elapsed() >= std::time::Duration::from_millis(500) {
            env.call_method(
                progress,
                "accept",
                "(J)V",
                &[jni::objects::JValue::Long(bytes as jlong)],
            )?;
            reported_at = std::time::Instant::now();
        }
    }
}

#[no_mangle]
pub extern "system" fn Java_zhiqiu_app_fileharbor_core_ftp_RustFtp_startServer(
    mut env: JNIEnv,
    _receiver: JObject,
    root: JString,
    port: jni::sys::jint,
    address: JString,
    anonymous: jboolean,
    username: JString,
    password: JString,
) {
    let result = (|| -> Result<(), Box<dyn std::error::Error>> {
        let root: String = env.get_string(&root)?.into();
        let address: String = env.get_string(&address)?.into();
        let username: String = env.get_string(&username)?.into();
        let password: String = env.get_string(&password)?.into();
        let accounts = if username.is_empty() {
            vec![]
        } else {
            vec![(username, password)]
        };
        crate::ftp_server::start(crate::ftp_server::Settings {
            root: root.into(),
            port: u16::try_from(port)?,
            address: address.parse()?,
            accounts,
            anonymous: anonymous != 0,
        })?;
        Ok(())
    })();
    if let Err(error) = result {
        let _ = env.throw_new("java/io/IOException", error.to_string());
    }
}

#[no_mangle]
pub extern "system" fn Java_zhiqiu_app_fileharbor_core_ftp_RustFtp_stopServer(
    _env: JNIEnv,
    _receiver: JObject,
) {
    crate::ftp_server::stop();
}

#[no_mangle]
pub extern "system" fn Java_zhiqiu_app_fileharbor_core_webdav_RustWebDav_requestMetadata(
    mut env: JNIEnv,
    _receiver: JObject,
    method: JString,
    url: JString,
    authorization: JString,
    headers: JObjectArray,
) -> jstring {
    let result = (|| -> Result<jstring, Box<dyn std::error::Error>> {
        let method: String = env.get_string(&method)?.into();
        let url: String = env.get_string(&url)?.into();
        let authorization = if authorization.is_null() {
            None
        } else {
            Some(String::from(env.get_string(&authorization)?))
        };
        let mut pairs = Vec::new();
        for index in (0..env.get_array_length(&headers)?).step_by(2) {
            let name = JString::from(env.get_object_array_element(&headers, index)?);
            let value = JString::from(env.get_object_array_element(&headers, index + 1)?);
            pairs.push((
                env.get_string(&name)?.into(),
                env.get_string(&value)?.into(),
            ));
        }
        let body = WEB_DAV.get_or_init(WebDavTransfer::new).metadata(
            &method,
            &url,
            authorization.as_deref(),
            &pairs,
        )?;
        Ok(env.new_string(body)?.into_raw())
    })();
    match result {
        Ok(body) => body,
        Err(error) => {
            let _ = env.throw_new("java/io/IOException", error.to_string());
            std::ptr::null_mut()
        }
    }
}

#[no_mangle]
pub extern "system" fn Java_zhiqiu_app_fileharbor_core_ftp_RustFtp_directory(
    mut env: JNIEnv,
    _receiver: JObject,
    host: JString,
    port: jni::sys::jint,
    username: JString,
    password: JString,
    remote: JString,
) -> jni::sys::jobjectArray {
    let result = (|| -> Result<jni::sys::jobjectArray, Box<dyn std::error::Error>> {
        let host: String = env.get_string(&host)?.into();
        let username: String = env.get_string(&username)?.into();
        let password: String = env.get_string(&password)?.into();
        let mut ftp = connect_ftp(&host, u16::try_from(port)?, &username, &password)?;
        let mut fields = Vec::new();
        if !remote.is_null() {
            let remote: String = env.get_string(&remote)?.into();
            if remote.contains(['\r', '\n']) {
                return Err(std::io::Error::other("Invalid FTP path").into());
            }
            for line in ftp.list(Some(&remote))? {
                if line.is_empty() || line.starts_with("total ") {
                    continue;
                }
                let Ok(entry) = line.parse::<suppaftp::list::File>() else {
                    // A legacy server may use a LIST format that only Commons Net supports.
                    return Ok(std::ptr::null_mut());
                };
                let modified = entry
                    .modified()
                    .duration_since(std::time::UNIX_EPOCH)
                    .map(|duration| duration.as_millis())
                    .unwrap_or(0);
                fields.extend([
                    entry.name().to_owned(),
                    entry.is_directory().to_string(),
                    entry.size().to_string(),
                    modified.to_string(),
                ]);
            }
        }
        let _ = ftp.quit();
        let output = env.new_object_array(
            fields.len().try_into()?,
            "java/lang/String",
            JObject::null(),
        )?;
        for (index, field) in fields.into_iter().enumerate() {
            let value = env.new_string(field)?;
            let value = env.auto_local(value);
            env.set_object_array_element(&output, index as i32, &*value)?;
        }
        Ok(output.into_raw())
    })();
    match result {
        Ok(output) => output,
        Err(_) => {
            let _ = env.throw_new(
                "java/io/IOException",
                "FTP connection or directory request failed",
            );
            std::ptr::null_mut()
        }
    }
}
