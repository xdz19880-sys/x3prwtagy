# Force ADB Detection (USB)

This screen is intentionally a **read-only detector**. It reports:

- the current X3Pro transport state and byte counters;
- Android USB Accessory API entries exposed to the phone;
- USB host devices/interfaces exposed to the phone, including the standard ADB interface signature (`class 0xff`, `subclass 0x42`, `protocol 0x01`);
- selected values from the saved Carbit PXC client-info payload.

It does not enable ADB, change Android properties, send undocumented ADB/PXC packets, scan undocumented network ports, modify the head-unit filesystem, or flash firmware. `supportRVForAdb=true` is treated as a reported capability hint, not proof of an available ADB shell.

For the current ARK1668E / JSBD43-ARKS setup, the captured `CNXN` log shows the head unit initiating an ADB-like transport toward the phone. This is consistent with the phone acting as the device-side endpoint in that connection, not evidence that the phone can open a shell on the head unit.
