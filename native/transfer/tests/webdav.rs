use fileharbor_transfer::WebDavTransfer;
use std::fs::{self, OpenOptions};
use std::io::{BufRead, BufReader, Read, Write};
use std::net::TcpListener;
use std::thread;
use std::time::{Duration, SystemTime, UNIX_EPOCH};

#[test]
fn streams_put_and_get_over_http() {
    let listener = TcpListener::bind("127.0.0.1:0").unwrap();
    let url = format!("http://{}/file", listener.local_addr().unwrap());
    let payload: Vec<u8> = (0..4 * 1024 * 1024)
        .map(|index| (index % 251) as u8)
        .collect();
    let expected = payload.clone();
    let server = thread::spawn(move || {
        for method in ["PUT", "GET", "PROPFIND"] {
            let (socket, _) = listener.accept().unwrap();
            socket
                .set_read_timeout(Some(Duration::from_secs(5)))
                .unwrap();
            let mut socket = BufReader::new(socket);
            let mut headers = String::new();
            loop {
                let mut line = String::new();
                assert!(socket.read_line(&mut line).unwrap() > 0);
                if line == "\r\n" {
                    break;
                }
                headers.push_str(&line);
            }
            assert!(headers.starts_with(&format!("{method} /file ")));
            assert!(headers
                .to_ascii_lowercase()
                .contains("authorization: basic "));
            if method == "PUT" {
                assert!(headers
                    .to_ascii_lowercase()
                    .contains("content-length: 4194304"));
                let mut received = vec![0; expected.len()];
                socket.read_exact(&mut received).unwrap();
                assert_eq!(received, expected);
                socket
                    .get_mut()
                    .write_all(
                        b"HTTP/1.1 201 Created\r\nContent-Length: 0\r\nConnection: close\r\n\r\n",
                    )
                    .unwrap();
            } else if method == "PROPFIND" {
                assert!(headers.to_ascii_lowercase().contains("depth: 1"));
                socket.get_mut().write_all(
                    b"HTTP/1.1 207 Multi-Status\r\nContent-Length: 14\r\nConnection: close\r\n\r\n<multistatus/>",
                ).unwrap();
            } else {
                let output = socket.get_mut();
                write!(
                    output,
                    "HTTP/1.1 200 OK\r\nContent-Length: {}\r\nConnection: close\r\n\r\n",
                    expected.len()
                )
                .unwrap();
                output.write_all(&expected).unwrap();
            }
        }
    });

    let nonce = SystemTime::now()
        .duration_since(UNIX_EPOCH)
        .unwrap()
        .as_nanos();
    let directory = std::env::temp_dir().join(format!(
        "fileharbor-transfer-{}-{nonce}",
        std::process::id()
    ));
    fs::create_dir(&directory).unwrap();
    let original = directory.join("original");
    let downloaded = directory.join("downloaded");
    fs::write(&original, &payload).unwrap();
    let mut destination = OpenOptions::new()
        .write(true)
        .create_new(true)
        .open(&downloaded)
        .unwrap();
    let client = WebDavTransfer::new();
    let auth = Some("Basic dGVzdDp0ZXN0");
    client.upload(&url, auth, &original).unwrap();
    assert_eq!(
        client.download(&url, auth, &mut destination).unwrap(),
        payload.len() as u64
    );
    assert_eq!(fs::read(downloaded).unwrap(), payload);
    assert_eq!(
        client
            .metadata("PROPFIND", &url, auth, &[("Depth".into(), "1".into())])
            .unwrap(),
        "<multistatus/>"
    );
    server.join().unwrap();
    fs::remove_dir_all(directory).unwrap();
}
