# Hanshow Nebula Lab

A local Windows-first development server and control-panel scaffold for experimenting with a Hanshow Nebula 346Y-N electronic shelf label.

> **Important:** This is a local lab/API scaffold, not a verified Hanshow-compatible backend and not a radio transmitter. It does not claim to pair with or update the label. Actual label communication may require a compatible Hanshow gateway, supported commissioning method, credentials, and the model's documented protocol. The Handy Link app's Config URL may expect Hanshow's own configuration service/API; this project's URL is not guaranteed to be accepted by that app.

## What is included

- FastAPI server bound to your laptop's LAN interfaces.
- Browser dashboard at `/`.
- Health check at `/health`.
- Local configuration and label inventory endpoints.
- A safe job queue that records proposed display updates for later protocol integration. It does **not** transmit them to the label.
- Windows launch scripts and LAN troubleshooting notes.

## Run at school (Windows 10/11)

1. Download/clone this repository onto your laptop.
2. Open the folder in File Explorer.
3. Double-click `START-WINDOWS.bat`.
4. The script installs Python dependencies and starts the server on port **8000**.
5. On the laptop, open `http://127.0.0.1:8000`.
6. On your iPhone, connect to the **same Wi-Fi network** and open `http://LAPTOP-IP:8000`, replacing `LAPTOP-IP` with the laptop's Wi-Fi IPv4 address.

To find the laptop IP, open Command Prompt and run:

```bat
ipconfig
```

Under the active Wi-Fi adapter, find **IPv4 Address** (often something like `192.168.x.x` or `10.x.x.x`). Do not use `192.0.2.1`; that address range is reserved for documentation examples and is not your laptop.

## Windows firewall / school Wi-Fi

- Allow Python on **Private networks** if Windows asks.
- If the school Wi-Fi uses client isolation, devices may be blocked from connecting to each other. In that case, your iPhone will not reach the laptop even when both show the same Wi-Fi name.
- School networks may block local device-to-device traffic or unknown services. Do not bypass school network controls; test on a network where you have permission.
- Keep the server on a trusted network. It is intended for local testing, not direct public internet exposure.

## Handy Link Config URL

The app's Config URL is likely a vendor service/configuration endpoint, not simply any web server address. You can test basic reachability with this server's URL, for example `http://192.168.1.20:8000`, **only if the app accepts HTTP**. If it requires HTTPS or expects a Hanshow-specific response/API, this lab server will not be sufficient. A successful browser health check proves only that the local server is reachable, not that Handy Link will authenticate or that the label can be programmed.

## API

- `GET /` — dashboard
- `GET /health` — server status and LAN bind info
- `GET /api/config` — lab configuration
- `GET /api/labels` — saved label inventory
- `POST /api/labels` — add/update a label record
- `GET /api/jobs` — inspect queued display jobs
- `POST /api/jobs` — queue a proposed display job (not transmitted)

Example:

```powershell
Invoke-RestMethod http://127.0.0.1:8000/health
```

## Development

```powershell
py -m venv .venv
.venv\Scripts\Activate.ps1
pip install -r requirements.txt
py -m uvicorn app:app --host 0.0.0.0 --port 8000
```

## Next protocol step

Before implementing real label updates, identify the actual transport and controller for the 346Y-N, and obtain legitimate protocol/API documentation or a supported gateway. Do not assume Bluetooth, NFC, Wi-Fi, or a particular radio band from the model name alone.


## Android NFC Inspector

A read-only Android diagnostic project for the Hanshow Nebula Type 4 NFC interface is in [android-nfc-inspector](android-nfc-inspector/README.md).

The GitHub Actions workflow **Build Android NFC Inspector** builds a debug APK. Open the latest successful workflow run under Actions and download the `nebula-nfc-inspector-debug` artifact.


## Windows Android build

Inside `android-nfc-inspector`, run `SETUP-WINDOWS.bat` once, then `BUILD-WINDOWS.bat`. The project includes `gradlew.bat` and a `gradle.bat` alias; no system Gradle installation is required. Android Studio and Android SDK Platform 35 are still required. See [the Windows build guide](android-nfc-inspector/README.md).
