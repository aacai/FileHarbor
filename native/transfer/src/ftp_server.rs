use async_trait::async_trait;
use libunftp::{options::Shutdown, ServerBuilder};
use std::fmt::{self, Debug};
use std::io;
use std::net::{Ipv4Addr, TcpListener};
use std::path::PathBuf;
use std::sync::Mutex;
use std::thread::{self, JoinHandle};
use tokio::sync::oneshot;
use unftp_core::auth::{AuthenticationError, Authenticator, Credentials, Principal};
use unftp_sbe_fs::Filesystem;

pub struct Settings {
    pub root: PathBuf,
    pub port: u16,
    pub address: Ipv4Addr,
    pub anonymous: bool,
    pub accounts: Vec<(String, String)>,
}

struct Accounts {
    anonymous: bool,
    users: Vec<(String, String)>,
}

impl Debug for Accounts {
    fn fmt(&self, formatter: &mut fmt::Formatter<'_>) -> fmt::Result {
        formatter.write_str("FileHarbor FTP accounts")
    }
}

#[async_trait]
impl Authenticator for Accounts {
    async fn authenticate(
        &self,
        username: &str,
        creds: &Credentials,
    ) -> Result<Principal, AuthenticationError> {
        if (self.anonymous && username.eq_ignore_ascii_case("anonymous"))
            || self.users.iter().any(|(user, password)| {
                username == user && creds.password.as_deref() == Some(password.as_str())
            })
        {
            return Ok(Principal {
                username: username.to_owned(),
            });
        }
        Err(AuthenticationError::BadPassword)
    }
}

struct Running {
    stop: oneshot::Sender<()>,
    thread: JoinHandle<()>,
}

static SERVER: Mutex<Option<Running>> = Mutex::new(None);

pub fn start(settings: Settings) -> Result<u16, Box<dyn std::error::Error>> {
    let mut active = SERVER
        .lock()
        .map_err(|_| io::Error::other("FTP state is unavailable"))?;
    if active.is_some() {
        return Err(io::Error::other("FTP server is already running").into());
    }
    let Settings {
        root,
        port,
        address,
        accounts,
        anonymous,
    } = settings;
    Filesystem::new(root.clone())?;
    let listener = TcpListener::bind(("0.0.0.0", port))?;
    let bound_port = listener.local_addr()?.port();
    listener.set_nonblocking(true)?;
    let runtime = tokio::runtime::Builder::new_current_thread()
        .enable_all()
        .build()?;
    let listener = {
        let _entered = runtime.enter();
        tokio::net::TcpListener::from_std(listener)?
    };
    let (stop, signal) = oneshot::channel();
    let server = ServerBuilder::with_authenticator(
        Box::new(move || Filesystem::new(root.clone()).expect("FTP root must be accessible")),
        std::sync::Arc::new(Accounts {
            anonymous,
            users: accounts,
        }),
    )
    .passive_host(address)
    .passive_ports(30000..=30099)
    .shutdown_indicator(async move {
        let _ = signal.await;
        Shutdown::new().grace_period(std::time::Duration::from_secs(1))
    })
    .build()?;
    let thread = thread::Builder::new()
        .name("fileharbor-ftp".into())
        .spawn(move || {
            let _ = runtime.block_on(server.listen_with_listener(listener));
        })?;
    *active = Some(Running { stop, thread });
    Ok(bound_port)
}

pub fn stop() {
    if let Ok(mut active) = SERVER.lock() {
        if let Some(running) = active.take() {
            let _ = running.stop.send(());
            let _ = running.thread.join();
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;
    use std::io::{Cursor, Read};
    use suppaftp::{types::FileType, FtpStream};

    #[test]
    fn authenticates_transfers_and_restarts() {
        let root = std::env::temp_dir().join(format!("fileharbor-ftp-{}", std::process::id()));
        std::fs::create_dir(&root).unwrap();
        let settings = || Settings {
            root: root.clone(),
            port: 0,
            address: Ipv4Addr::LOCALHOST,
            anonymous: false,
            accounts: vec![("fileharbor".into(), "test-password".into())],
        };
        let port = start(settings()).unwrap();
        let address = (Ipv4Addr::LOCALHOST, port);
        let mut rejected = FtpStream::connect(address).unwrap();
        assert!(rejected.login("anonymous", "ignored").is_err());
        drop(rejected);
        let mut client = FtpStream::connect(address).unwrap();
        client.login("fileharbor", "test-password").unwrap();
        client.transfer_type(FileType::Binary).unwrap();
        client
            .put_file("中文.bin", &mut Cursor::new([0, 1, 255]))
            .unwrap();
        let mut received = Vec::new();
        let mut stream = client.retr_as_stream("中文.bin").unwrap();
        stream.read_to_end(&mut received).unwrap();
        stream.finish().unwrap();
        assert_eq!(received, [0, 1, 255]);
        client.quit().unwrap();
        stop();
        start(settings()).unwrap();
        stop();
        std::fs::remove_dir_all(root).unwrap();
    }
}
