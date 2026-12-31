# Autocam

An automatic spectator camera for Minecraft streams. It finds the hottest fight on the server, flies there and cuts between angles by itself, like a live broadcast.

**[อ่านภาษาไทย](#ภาษาไทย)**

![The camera filming two players](docs/camera.png)

| Game | File | Also needed |
|---|---|---|
| Forge 1.20.1 | `autocam-1.4.0.jar` | nothing |
| Fabric 26.3 | `autocam-1.4.0+mc26.3.jar` | Fabric API |

Put the jar on the server and on the computer that runs the camera account. Other players do not need it.

## Who is filmed

- **Every player on the server.** Autocam counts damage and knock-outs itself. Fights against mobs count half (`mobFights`, 0 = not at all).
- **With the Fair Roll mod (1.61.0 or newer) installed:** only the members of the running event, while they fight.

## How to use it

1. Write the name of the camera account into `accounts` in `serverconfig/autocam-server.toml`, inside the server's world folder.
2. Join with that account and run `/autocam on` as an operator.

The camera account stays a spectator while Autocam is on, so do not use the account you play with.

| Command | Effect |
|---|---|
| `/autocam on` / `off` / `status` | switch on / off / show what it is doing |
| `/autocam style action` / `broadcast` / `tower` | close at street level / sports broadcast / fixed high camera |
| `/autocam pin <player>` / `release` | stay with one player / choose freely again |
| `/autocam preview <target>` / `preview stop` | try the camera on one target (as a spectator) |

## Building

- `forge-1.20.1`: JDK 17, then `gradlew build`
- `fabric-26.3`: see [BUILD.txt](fabric-26.3/tool/BUILD.txt)

The `stubs` folders stand in for Fair Roll while compiling. Neither version needs it.

| File | What it does |
|---|---|
| `OpenFights.java` | counts the fights on the server |
| `FairRollFights.java` | reads the Fair Roll event instead |
| `Cam.java`, `Director.java` | decide whom to film |
| `client/ClientCam.java` | flies the camera |

## Not tested yet

Tested with simulated players only. Not tried yet: a server with real players, a camera computer separate from the server, and recording with OBS.

## License

[MIT](LICENSE)

---

## ภาษาไทย

มอดจับมุมกล้องอัตโนมัติ หาคนที่กำลังสู้น่าดูที่สุดบนเซิร์ฟเวอร์ แล้วบินกล้องไปถ่ายและตัดมุมเองแบบไลฟ์สด

**ลงที่ไหน:** เซิร์ฟเวอร์กับเครื่องที่เปิดบัญชีกล้อง ผู้เล่นทั่วไปไม่ต้องลง ตัว Fabric 26.3 ต้องมี Fabric API ด้วย

**ถ่ายใคร**

- ผู้เล่นทุกคนบนเซิร์ฟเวอร์ มอดนับดาเมจและการล้มเอง สู้กับมอนสเตอร์นับครึ่งเดียว (`mobFights`, 0 = ไม่นับ)
- ถ้าลง Fair Roll 1.61.0 ขึ้นไป จะถ่ายเฉพาะคนในอีเวนต์ช่วงต่อสู้

**เริ่มใช้**

1. ใส่ชื่อบัญชีกล้องที่ `accounts` ในไฟล์ `serverconfig/autocam-server.toml` ในโฟลเดอร์โลกของเซิร์ฟเวอร์
2. ให้บัญชีกล้องเข้าเซิร์ฟเวอร์ แล้วพิมพ์ `/autocam on` (ต้องเป็น OP)

ระหว่างที่เปิด บัญชีกล้องจะเป็น spectator ตลอด อย่าใช้บัญชีที่เล่นเอง

| คำสั่ง | ผล |
|---|---|
| `/autocam on` / `off` / `status` | เปิด / ปิด / ดูสถานะ |
| `/autocam style action` / `broadcast` / `tower` | ระดับถนนใกล้ตัว / แบบถ่ายทอดกีฬา / กล้องหออยู่กับที่ |
| `/autocam pin <ผู้เล่น>` / `release` | ล็อกกล้องที่คนเดียว / ปล่อย |
| `/autocam preview <เป้า>` / `preview stop` | ลองมุมกล้องกับเป้าที่เลือก (ต้องเป็น spectator) |
