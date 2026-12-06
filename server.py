import http.server
import socketserver
import os
import shutil
import urllib.parse

PORT = 3000
BASE_DIR = os.path.dirname(os.path.abspath(__file__))
DIRECTORY = os.path.join(BASE_DIR, "public")
APP_VERSION_TAG = "1.2.80+95"
FILE_VERSION_TAG = "v1.2.80_95"


def copy_if_changed(src, dst):
    if os.path.isfile(dst):
        s_stat = os.stat(src)
        d_stat = os.stat(dst)
        if s_stat.st_size == d_stat.st_size and int(s_stat.st_mtime) == int(d_stat.st_mtime):
            return
    shutil.copy2(src, dst)


def sync_latest_build_artifacts():
    os.makedirs(os.path.join(BASE_DIR, "public/downloads"), exist_ok=True)
    os.makedirs(os.path.join(BASE_DIR, "downloads"), exist_ok=True)
    os.makedirs(os.path.join(BASE_DIR, "AAB_DOWNLOAD"), exist_ok=True)
    os.makedirs(os.path.join(BASE_DIR, "APK_DOWNLOAD"), exist_ok=True)
    os.makedirs(os.path.join(BASE_DIR, "public/AAB_DOWNLOAD"), exist_ok=True)
    os.makedirs(os.path.join(BASE_DIR, "public/APK_DOWNLOAD"), exist_ok=True)
    os.makedirs(os.path.join(BASE_DIR, "public/download-aab"), exist_ok=True)

    src_rep = os.path.join(BASE_DIR, "Build_Verification_Report.txt")
    if os.path.isfile(src_rep):
        for dst in [
            os.path.join(BASE_DIR, "public/Build_Verification_Report.txt"),
            os.path.join(BASE_DIR, f"public/downloads/Build_Verification_Report_{FILE_VERSION_TAG}.txt"),
        ]:
            copy_if_changed(src_rep, dst)

    src_aab = os.path.join(BASE_DIR, "app/build/outputs/bundle/release/app-release.aab")
    if os.path.isfile(src_aab):
        for dst in [
            os.path.join(BASE_DIR, f"Sahityer_Iccheghuri_{FILE_VERSION_TAG}_Signed_Release.aab"),
            os.path.join(BASE_DIR, f"public/Sahityer_Iccheghuri_{FILE_VERSION_TAG}_Signed_Release.aab"),
            os.path.join(BASE_DIR, f"public/downloads/Sahityer_Iccheghuri_{FILE_VERSION_TAG}_Signed_Release.aab"),
            os.path.join(BASE_DIR, "public/downloads/app-release.aab"),
            os.path.join(BASE_DIR, "public/app-release.aab"),
            os.path.join(BASE_DIR, "public/AAB_DOWNLOAD/app-release.aab"),
            os.path.join(BASE_DIR, "public/download-aab/app-release.aab"),
            os.path.join(BASE_DIR, "downloads/app-release.aab"),
            os.path.join(BASE_DIR, "AAB_DOWNLOAD/app-release.aab"),
            os.path.join(BASE_DIR, "app-release.aab"),
        ]:
            copy_if_changed(src_aab, dst)

    src_rel_apk = os.path.join(BASE_DIR, "app/build/outputs/apk/release/app-release.apk")
    if os.path.isfile(src_rel_apk):
        for dst in [
            os.path.join(BASE_DIR, f"Sahityer_Iccheghuri_{FILE_VERSION_TAG}_Signed_Release.apk"),
            os.path.join(BASE_DIR, f"public/Sahityer_Iccheghuri_{FILE_VERSION_TAG}_Signed_Release.apk"),
            os.path.join(BASE_DIR, f"public/downloads/Sahityer_Iccheghuri_{FILE_VERSION_TAG}_Signed_Release.apk"),
            os.path.join(BASE_DIR, "public/downloads/app-release.apk"),
            os.path.join(BASE_DIR, "public/app-release.apk"),
            os.path.join(BASE_DIR, "public/APK_DOWNLOAD/app-release.apk"),
            os.path.join(BASE_DIR, "downloads/app-release.apk"),
            os.path.join(BASE_DIR, "APK_DOWNLOAD/app-release.apk"),
            os.path.join(BASE_DIR, "app-release.apk"),
        ]:
            copy_if_changed(src_rel_apk, dst)

    src_dbg_apk = os.path.join(BASE_DIR, "app/build/outputs/apk/debug/app-debug.apk")
    if os.path.isfile(src_dbg_apk):
        for dst in [
            os.path.join(BASE_DIR, f"Sahityer_Iccheghuri_{FILE_VERSION_TAG}_Debug.apk"),
            os.path.join(BASE_DIR, f"public/Sahityer_Iccheghuri_{FILE_VERSION_TAG}_Debug.apk"),
            os.path.join(BASE_DIR, f"public/downloads/Sahityer_Iccheghuri_{FILE_VERSION_TAG}_Debug.apk"),
            os.path.join(BASE_DIR, "public/downloads/app-debug.apk"),
            os.path.join(BASE_DIR, "public/app-debug.apk"),
            os.path.join(BASE_DIR, "public/APK_DOWNLOAD/app-debug.apk"),
            os.path.join(BASE_DIR, "downloads/app-debug.apk"),
            os.path.join(BASE_DIR, "APK_DOWNLOAD/app-debug.apk"),
            os.path.join(BASE_DIR, "app-debug.apk"),
        ]:
            copy_if_changed(src_dbg_apk, dst)

    # Security safeguard: ensure no keystore files are ever present under public/
    for root_dir, _, files in os.walk(DIRECTORY):
        for fname in files:
            if fname.lower().endswith((".jks", ".keystore", ".p12", ".pfx", ".bks")):
                try:
                    os.remove(os.path.join(root_dir, fname))
                except OSError:
                    pass


APK_PATHS = [
    os.path.join(BASE_DIR, "app/build/outputs/apk/debug/app-debug.apk"),
    os.path.join(BASE_DIR, f"Sahityer_Iccheghuri_{FILE_VERSION_TAG}_Debug.apk"),
    os.path.join(BASE_DIR, f"public/Sahityer_Iccheghuri_{FILE_VERSION_TAG}_Debug.apk"),
    os.path.join(BASE_DIR, f"public/downloads/Sahityer_Iccheghuri_{FILE_VERSION_TAG}_Debug.apk"),
    os.path.join(BASE_DIR, "downloads/app-debug.apk"),
    os.path.join(BASE_DIR, "APK_DOWNLOAD/app-debug.apk"),
    os.path.join(BASE_DIR, "public/app-debug.apk"),
    os.path.join(BASE_DIR, "app-debug.apk"),
]

RELEASE_APK_PATHS = [
    os.path.join(BASE_DIR, "app/build/outputs/apk/release/app-release.apk"),
    os.path.join(BASE_DIR, f"Sahityer_Iccheghuri_{FILE_VERSION_TAG}_Signed_Release.apk"),
    os.path.join(BASE_DIR, f"public/Sahityer_Iccheghuri_{FILE_VERSION_TAG}_Signed_Release.apk"),
    os.path.join(BASE_DIR, f"public/downloads/Sahityer_Iccheghuri_{FILE_VERSION_TAG}_Signed_Release.apk"),
    os.path.join(BASE_DIR, "downloads/app-release.apk"),
    os.path.join(BASE_DIR, "APK_DOWNLOAD/app-release.apk"),
    os.path.join(BASE_DIR, "public/app-release.apk"),
    os.path.join(BASE_DIR, "app-release.apk"),
]

AAB_PATHS = [
    os.path.join(BASE_DIR, "app/build/outputs/bundle/release/app-release.aab"),
    os.path.join(BASE_DIR, f"Sahityer_Iccheghuri_{FILE_VERSION_TAG}_Signed_Release.aab"),
    os.path.join(BASE_DIR, f"public/Sahityer_Iccheghuri_{FILE_VERSION_TAG}_Signed_Release.aab"),
    os.path.join(BASE_DIR, f"public/downloads/Sahityer_Iccheghuri_{FILE_VERSION_TAG}_Signed_Release.aab"),
    os.path.join(BASE_DIR, "downloads/app-release.aab"),
    os.path.join(BASE_DIR, "AAB_DOWNLOAD/app-release.aab"),
    os.path.join(BASE_DIR, "public/app-release.aab"),
    os.path.join(BASE_DIR, "app-release.aab"),
]

REPORT_PATHS = [
    os.path.join(BASE_DIR, "Build_Verification_Report.txt"),
    os.path.join(BASE_DIR, "public/Build_Verification_Report.txt"),
]

SOURCE_ZIP_PATHS = [
    os.path.join(BASE_DIR, f"public/downloads/Sahityer_Iccheghuri_{FILE_VERSION_TAG}_Source_Code.zip"),
    os.path.join(BASE_DIR, f"public/Sahityer_Iccheghuri_{FILE_VERSION_TAG}_Source_Code.zip"),
    os.path.join(BASE_DIR, f"Sahityer_Iccheghuri_{FILE_VERSION_TAG}_Source_Code.zip"),
]


def resolve_file(paths):
    for p in paths:
        if os.path.isfile(p) and os.path.getsize(p) > 0:
            return p
    return None


class CustomHandler(http.server.SimpleHTTPRequestHandler):
    protocol_version = "HTTP/1.1"

    def __init__(self, *args, **kwargs):
        super().__init__(*args, directory=DIRECTORY, **kwargs)

    def serve_download_file(self, file_path, content_type, attachment_filename, is_head=False):
        if not file_path or not os.path.isfile(file_path):
            self.send_error(404, f"File {attachment_filename} not found")
            return

        file_size = os.path.getsize(file_path)
        range_header = self.headers.get("Range")

        if range_header and range_header.startswith("bytes="):
            try:
                range_spec = range_header[6:].split(",")[0].strip()
                parts = range_spec.split("-")
                if parts[0] == "":
                    suffix_len = int(parts[1])
                    start = max(0, file_size - suffix_len)
                    end = file_size - 1
                else:
                    start = int(parts[0])
                    end = int(parts[1]) if len(parts) > 1 and parts[1] else file_size - 1

                if start >= file_size or end >= file_size or start > end:
                    self.send_response(416)
                    self.send_header("Content-Range", f"bytes */{file_size}")
                    self.send_header("Content-Length", "0")
                    self.send_header("Access-Control-Allow-Origin", "*")
                    self.end_headers()
                    return

                length = end - start + 1
                self.send_response(206)
                self.send_header("Content-Type", content_type)
                self.send_header("Content-Disposition", f'attachment; filename="{attachment_filename}"')
                self.send_header("Content-Range", f"bytes {start}-{end}/{file_size}")
                self.send_header("Content-Length", str(length))
                self.send_header("Accept-Ranges", "bytes")
                self.send_header("Cache-Control", "no-store, no-cache, must-revalidate")
                self.send_header("X-Content-Type-Options", "nosniff")
                self.send_header("Access-Control-Allow-Origin", "*")
                self.end_headers()

                if not is_head:
                    with open(file_path, "rb") as f:
                        f.seek(start)
                        rem = length
                        while rem > 0:
                            buf = f.read(min(65536, rem))
                            if not buf:
                                break
                            self.wfile.write(buf)
                            rem -= len(buf)
                return
            except (BrokenPipeError, ConnectionResetError, ConnectionAbortedError):
                return
            except Exception:
                pass

        self.send_response(200)
        self.send_header("Content-Type", content_type)
        self.send_header("Content-Disposition", f'attachment; filename="{attachment_filename}"')
        self.send_header("Content-Length", str(file_size))
        self.send_header("Accept-Ranges", "bytes")
        self.send_header("Cache-Control", "no-store, no-cache, must-revalidate")
        self.send_header("X-Content-Type-Options", "nosniff")
        self.send_header("Access-Control-Allow-Origin", "*")
        self.end_headers()

        if not is_head:
            with open(file_path, "rb") as f:
                while True:
                    buf = f.read(65536)
                    if not buf:
                        break
                    try:
                        self.wfile.write(buf)
                    except (BrokenPipeError, ConnectionResetError, ConnectionAbortedError):
                        break

    def handle_request(self, is_head=False):
        parsed_url = urllib.parse.urlsplit(self.path)
        decoded_path = urllib.parse.unquote(parsed_url.path)
        clean_path = decoded_path.strip("/")
        lower_path = clean_path.lower()

        blocked_extensions = (".jks", ".keystore", ".p12", ".pfx", ".bks")
        blocked_exact_paths = (
            "iccheghuri.jks",
            "download-keystore",
            "keystore",
            "downloads/iccheghuri.jks",
            "public/iccheghuri.jks",
        )
        if (
            lower_path in blocked_exact_paths
            or lower_path.endswith(blocked_extensions)
            or "keystore" in lower_path
            or "iccheghuri.jks" in lower_path
        ):
            self.send_error(403, "Forbidden")
            return True

        if lower_path == "favicon.ico":
            self.send_response(204)
            self.send_header("Content-Length", "0")
            self.end_headers()
            return True

        if lower_path in ("health", "status"):
            payload = f'{{"status":"ok","version":"{APP_VERSION_TAG}"}}'.encode("utf-8")
            self.send_response(200)
            self.send_header("Content-Type", "application/json; charset=utf-8")
            self.send_header("Content-Length", str(len(payload)))
            self.send_header("Access-Control-Allow-Origin", "*")
            self.end_headers()
            if not is_head:
                self.wfile.write(payload)
            return True

        if (
            lower_path.endswith("build_verification_report.txt")
            or "build_verification_report" in lower_path
            or lower_path in ("report", "verification-report", "download-report")
        ):
            rep_file = resolve_file(REPORT_PATHS)
            self.serve_download_file(
                file_path=rep_file,
                content_type="text/plain; charset=utf-8",
                attachment_filename=f"Build_Verification_Report_{FILE_VERSION_TAG}.txt",
                is_head=is_head,
            )
            return True

        if (
            lower_path.endswith(".zip")
            or lower_path in ("download-source-zip", "source-zip", "download-zip", "source", "zip")
        ):
            zip_file = resolve_file(SOURCE_ZIP_PATHS)
            self.serve_download_file(
                file_path=zip_file,
                content_type="application/zip",
                attachment_filename=f"Sahityer_Iccheghuri_{FILE_VERSION_TAG}_Source_Code.zip",
                is_head=is_head,
            )
            return True

        if lower_path.endswith(".aab") or lower_path in (
            "download-aab",
            "aab",
            "release-aab",
            "download-aab/app-release.aab",
            "aab_download/app-release.aab",
            "apk_download/app-release.aab",
        ):
            aab_file = resolve_file(AAB_PATHS)
            self.serve_download_file(
                file_path=aab_file,
                content_type="application/octet-stream",
                attachment_filename=f"Sahityer_Iccheghuri_{FILE_VERSION_TAG}_Signed_Release.aab",
                is_head=is_head,
            )
            return True

        if (
            lower_path.endswith("app-release.apk")
            or lower_path.endswith("_signed_release.apk")
            or lower_path.endswith("-release.apk")
            or lower_path in ("download-release-apk", "release-apk")
        ):
            rel_apk_file = resolve_file(RELEASE_APK_PATHS)
            self.serve_download_file(
                file_path=rel_apk_file,
                content_type="application/vnd.android.package-archive",
                attachment_filename=f"Sahityer_Iccheghuri_{FILE_VERSION_TAG}_Signed_Release.apk",
                is_head=is_head,
            )
            return True

        if (
            lower_path.endswith("app-debug.apk")
            or lower_path.endswith("_debug.apk")
            or lower_path.endswith("-debug.apk")
            or lower_path in ("download-apk", "apk", "download-debug-apk", "debug-apk", "debug")
        ):
            apk_file = resolve_file(APK_PATHS)
            self.serve_download_file(
                file_path=apk_file,
                content_type="application/vnd.android.package-archive",
                attachment_filename=f"Sahityer_Iccheghuri_{FILE_VERSION_TAG}_Debug.apk",
                is_head=is_head,
            )
            return True

        return False

    def log_message(self, format, *args):
        pass

    def do_HEAD(self):
        try:
            if self.handle_request(is_head=True):
                return
            super().do_HEAD()
        except (BrokenPipeError, ConnectionResetError, ConnectionAbortedError):
            pass

    def do_GET(self):
        try:
            if self.handle_request(is_head=False):
                return
            super().do_GET()
        except (BrokenPipeError, ConnectionResetError, ConnectionAbortedError):
            pass


class ReusableThreadingTCPServer(socketserver.ThreadingTCPServer):
    allow_reuse_address = True
    daemon_threads = True
    request_queue_size = 128


if __name__ == "__main__":
    sync_latest_build_artifacts()
    with ReusableThreadingTCPServer(("0.0.0.0", PORT), CustomHandler) as httpd:
        httpd.serve_forever()
