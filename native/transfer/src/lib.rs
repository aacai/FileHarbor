mod android_jvm;
mod ftp_server;

use std::fs::File;
use std::io::{self, Read, Seek, SeekFrom};
use std::path::Path;

pub struct WebDavTransfer {
    agent: ureq::Agent,
}

impl WebDavTransfer {
    pub fn new() -> Self {
        Self {
            agent: ureq::AgentBuilder::new()
                .redirects(0)
                .timeout_connect(std::time::Duration::from_secs(10))
                .timeout_read(std::time::Duration::from_secs(30))
                .timeout_write(std::time::Duration::from_secs(30))
                .build(),
        }
    }

    pub fn download(
        &self,
        url: &str,
        authorization: Option<&str>,
        destination: &mut File,
    ) -> io::Result<u64> {
        let response = successful(self.request("GET", url, authorization).call())?;
        let expected = response
            .header("Content-Length")
            .and_then(|value| value.parse::<u64>().ok());
        destination.set_len(0)?;
        destination.seek(SeekFrom::Start(0))?;
        let bytes = io::copy(&mut response.into_reader(), destination)?;
        if expected.is_some_and(|length| length != bytes) {
            return Err(io::Error::new(
                io::ErrorKind::UnexpectedEof,
                "Incomplete download",
            ));
        }
        Ok(bytes)
    }

    pub fn upload(&self, url: &str, authorization: Option<&str>, source: &Path) -> io::Result<()> {
        let file = File::open(source)?;
        let length = file.metadata()?.len();
        successful(
            self.request("PUT", url, authorization)
                .set("Content-Type", "application/octet-stream")
                .set("Content-Length", &length.to_string())
                .send(file),
        )?;
        Ok(())
    }

    pub fn metadata(
        &self,
        method: &str,
        url: &str,
        authorization: Option<&str>,
        headers: &[(String, String)],
    ) -> io::Result<String> {
        let request = headers.iter().fold(
            self.request(method, url, authorization),
            |request, (name, value)| request.set(name, value),
        );
        let response = successful(request.call())?;
        if method != "PROPFIND" {
            return Ok(String::new());
        }
        const MAX_METADATA: u64 = 32 * 1024 * 1024;
        let mut body = String::new();
        response
            .into_reader()
            .take(MAX_METADATA + 1)
            .read_to_string(&mut body)?;
        if body.len() as u64 > MAX_METADATA {
            return Err(io::Error::other("WebDAV directory response exceeds 32 MiB"));
        }
        Ok(body)
    }

    fn request(&self, method: &str, url: &str, authorization: Option<&str>) -> ureq::Request {
        let request = self.agent.request(method, url);
        if let Some(header) = authorization {
            return request.set("Authorization", header);
        }
        request
    }
}

impl Default for WebDavTransfer {
    fn default() -> Self {
        Self::new()
    }
}

fn successful(result: Result<ureq::Response, ureq::Error>) -> io::Result<ureq::Response> {
    match result {
        Ok(response) if (200..300).contains(&response.status()) => Ok(response),
        Ok(response) | Err(ureq::Error::Status(_, response)) => Err(io::Error::other(format!(
            "WebDAV HTTP {}",
            response.status()
        ))),
        Err(ureq::Error::Transport(error)) => Err(io::Error::other(format!(
            "WebDAV transport {:?}",
            error.kind()
        ))),
    }
}
