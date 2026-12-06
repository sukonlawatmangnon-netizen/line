# The Forgotten Great One — ผู้ยิ่งใหญ่ที่ถูกลืม (Forge 1.20.1)

มอดสำหรับ Minecraft **1.20.1 + Forge 47.3.0+ (Java 17)**

## ติดตั้ง
1. ติดตั้ง Forge 1.20.1 (47.3.0 ขึ้นไป)
2. ใส่ `forgottengreat-1.0.0.jar` ลงในโฟลเดอร์ `mods/`
3. เข้าเกม — แกะเทา "อยากยิ่งใหญ่" จะเดินมาหาเจ้าของโลกคนแรกที่ล็อกอิน (มีตัวเดียวทั้งเซิร์ฟเวอร์)

## คอมไพล์เอง
```
./gradlew build          # ได้ไฟล์ build/libs/forgottengreat-1.0.0.jar
./gradlew runClient      # ทดลองเล่น
python3 tools/gen_textures.py && python3 tools/gen_sounds.py   # สร้างเท็กซ์เจอร์/เสียง/เพลงใหม่ (ต้องมี numpy, soundfile)
```

## คำสั่ง (OP)
- `/greatsheep respawn` เรียกแกะใหม่
- `/greatsheep kills <0-10>` ตั้งจำนวนครั้งที่ฆ่า (ทดสอบ)
- `/greatsheep boss` เรียกบอสทันที
- `/greatsheep reset` รีเซ็ตเรื่องราว
- ไข่เสก "ผู้ยิ่งใหญ่ที่ถูกลืม" อยู่ใน Creative Tab ของมอด

## ปุ่ม
- **R** ใช้พลังเกราะเมื่อใส่ครบชุด (เกราะอนาคต = Future Burst, เกราะวีรบุรุษ = Hero's Wrath)
