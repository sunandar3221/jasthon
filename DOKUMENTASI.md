# Buku Panduan & Dokumentasi Lengkap Jasthon

Halo, selamat datang di **Jasthon**! 👋

Dokumentasi ini ditulis khusus dengan bahasa yang santai, ramah, dan mudah dipahami — **bahkan kalau kamu belum pernah belajar bahasa pemrograman satu pun sebelumnya**. Anggap saja dokumen ini seperti teman belajar yang sabar menemani kamu dari langkah pertama sampai benar-benar paham!

---

## Daftar Isi

1. [Apa Itu Jasthon?](#1-apa-itu-jasthon)
2. [Cara Kerja & Kenapa Jasthon Spesial](#2-cara-kerja--kenapa-jasthon-spesial)
3. [Instalasi Cepat](#3-instalasi-cepat)
4. [Kamus LENGKAP Seluruh Sintaks Jasthon](#4-kamus-lengkap-seluruh-sintaks-jasthon)
   - [4.1 Komentar](#41-komentar)
   - [4.2 Nilai & Tipe Data Dasar (Literal)](#42-nilai--tipe-data-dasar-literal)
   - [4.3 Variabel & Aturan Wajib `${}`](#43-variabel--aturan-wajib-)
   - [4.4 Output & Input](#44-output--input)
   - [4.5 Semua Operator & Simbol](#45-semua-operator--simbol)
   - [4.6 Percabangan (`if`, `elif`, `elseif`, `else`, `otherwise`, `unless`, `match`, `when`, `case`)](#46-percabangan)
   - [4.7 Perulangan (`for`, `each`, `while`, `loop`, `repeat`, `until`, `break`, `continue`)](#47-perulangan)
   - [4.8 Fungsi (`fn`, `def`, `define`, `func`, `function`, `return`, Arrow Lambda, Pipe)](#48-fungsi-lambda--pipe-operator)
   - [4.9 List, Map, Indexing & Slicing](#49-list-map-indexing--slicing)
   - [4.10 Objek & Class OOP (`new`, `get`, `set`, `class`, `extends`, `self`, `super`)](#410-objek--class-oop)
   - [4.11 Penanganan Error (`try`, `catch`, `finally`, `throw`)](#411-penanganan-error)
   - [4.12 Modul & Import (`use`, `import`, `include`, `require`, `jimport`, `from ... import`, `jnew`)](#412-modul--import)
   - [4.13 Perintah Khusus FasthonJIT (`read`, `write`, `send`, `app`, `window`, `run`)](#413-perintah-khusus-fasthonjit)
5. [Kamus LENGKAP Fungsi Bawaan Global](#5-kamus-lengkap-fungsi-bawaan-global)
6. [Kamus LENGKAP Library Bawaan (Standard Modules)](#6-kamus-lengkap-library-bawaan-standard-modules)
7. [Interoperabilitas Java (Memanggil Library Java)](#7-interoperabilitas-java-memanggil-library-java)
8. [Konverter 3 Arah: Jasthon ↔ FasthonJIT ↔ Java](#8-konverter-3-arah-jasthon--fasthonjit--java)
9. [Perintah CLI & Mode Interaktif (REPL)](#9-perintah-cli--mode-interaktif-repl)
10. [Tutorial Belajar Jasthon dari Nol Sampai Mengerti](#10-tutorial-belajar-jasthon-dari-nol-sampai-mengerti)
11. [Mini Proyek Akhir: Kalkulator Kasir Sederhana](#11-mini-proyek-akhir-kalkulator-kasir-sederhana)
12. [Penutup](#12-penutup)

---

## 1. Apa Itu Jasthon?

**Jasthon** (ekstensi file `.jsn` atau `.jas`) adalah bahasa pemrograman modern yang berjalan di atas **JVM (Java Virtual Machine)** dan lahir dari bahasa [FasthonJIT](https://github.com/sunandar3221/fasthonjit).

Kalau diibaratkan:
- **Bahasa pemrograman tradisional** kadang terasa ribet karena penuh tanda kurung kurawal `{}`, titik koma `;`, titik dua `:`, dan aturan tipe data yang kaku.
- **Jasthon** dirancang supaya kamu bisa menulis kode yang **bersih, pendek, dan enak dibaca seperti kalimat biasa** — tapi di balik layar tetap punya **tenaga penuh ekosistem Java**!

Kamu bisa:
- Menjalankan file **Jasthon** (`.jsn`, `.jas`)
- Menjalankan file **FasthonJIT** (`.fsn`, `.eas`) secara langsung tanpa diubah!
- Memanggil **ribuan library Java** (seperti `ArrayList`, `HashMap`, `BigDecimal`, `LocalDate`, `Base64`, `MessageDigest`, `Pattern`, dll.)
- Mengubah kode bolak-balik antara **Jasthon ↔ FasthonJIT ↔ Java**!

---

## 2. Cara Kerja & Kenapa Jasthon Spesial

1. **Berbasis JVM**: Kode Jasthon berjalan di mana pun Java 21+ terpasang — **Windows, macOS, Linux, bahkan Android (Termux)**!
2. **Ramah Pemula**: Tidak wajib memakai `{}` atau `;`, dan blok kode selalu ditutup dengan kata `end` yang jelas sehingga mudah tahu di mana sebuah blok dimulai dan berakhir.
3. **Aturan Variabel yang Konsisten**: Di dalam teks (string), menampilkan variabel **WAJIB memakai `${nama}`**. Sintaks lama `$nama` sudah dihapus supaya tidak membingungkan.
4. **Satu Bahasa, Tiga Dunia**:
   - Bisa berkomunikasi dengan **Java**
   - Bisa dikonversi ke **FasthonJIT**
   - Bisa dikonversi dari/ke **Java**

---

## 3. Instalasi Cepat

Jasthon membutuhkan **Java 21+** (jika belum punya, pasang dulu).

- **Windows (PowerShell)**:
  ```powershell
  winget install EclipseAdoptium.Temurin.21.JDK
  irm https://raw.githubusercontent.com/sunandar3221/jasthon/main/install.ps1 | iex
  ```
- **macOS**:
  ```bash
  brew install openjdk@21
  curl -fsSL https://raw.githubusercontent.com/sunandar3221/jasthon/main/install.sh | bash
  ```
- **Linux (Ubuntu/Debian)**:
  ```bash
  sudo apt update && sudo apt install openjdk-21-jre -y
  curl -fsSL https://raw.githubusercontent.com/sunandar3221/jasthon/main/install.sh | bash
  ```
- **Android (Termux)**:
  ```bash
  pkg update && pkg install openjdk-21 curl -y
  curl -fsSL https://raw.githubusercontent.com/sunandar3221/jasthon/main/install.sh | bash
  ```

Cek apakah sudah berhasil terpasang:
```bash
jasthon --version
```
Untuk panduan instalasi lebih lengkap (termasuk manual & build dari source), lihat [README.md](README.md).

---

## 4. Kamus LENGKAP Seluruh Sintaks Jasthon

Tenang, kamu tidak perlu menghafal semuanya sekaligus! Bagian ini adalah referensi lengkap supaya kapan pun kamu lupa satu sintaks, tinggal cari di sini.

### 4.1 Komentar

Komentar adalah catatan untuk manusia. Komputer akan mengabaikannya. Jasthon mendukung **semua gaya komentar populer**:

| Gaya Komentar | Contoh | Keterangan |
| :--- | :--- | :--- |
| `#` | `# Ini komentar` | Komentar satu baris (gaya Python) |
| `//` | `// Ini komentar` | Komentar satu baris (gaya Java/JS) |
| `/* ... */` | `/* Komentar banyak baris */` | Komentar blok (gaya Java/C) |
| `--` | `-- Ini komentar` | Komentar satu baris (gaya Lua) |
| `--[[ ... ]]` | `--[[ Komentar banyak baris ]]` | Komentar blok (gaya Lua) |

### 4.2 Nilai & Tipe Data Dasar (Literal)

| Tipe | Contoh | Penjelasan |
| :--- | :--- | :--- |
| Bilangan bulat (`int`) | `0`, `42`, `-10`, `1_000_000` | Boleh pakai `_` agar mudah dibaca |
| Heksadesimal | `0xFF`, `0x1A` | Bilangan basis 16 (hasil: `255`, `26`) |
| Biner | `0b1010` | Bilangan basis 2 (hasil: `10`) |
| Desimal (`float`) | `3.14`, `-0.5`, `1.5e3` | Angka berkoma & notasi ilmiah |
| Teks (`string`) | `"Halo"`, `'Hai'`, `"""multi baris"""` | Kutip tunggal, ganda, atau 3 kutip untuk banyak baris (smart quote `“ ” ‘ ’` juga didukung) |
| Boolean (`bool`) | `true`, `True`, `TRUE`, `false`, `False`, `FALSE` | Nilai benar atau salah |
| Kosong (`nil`) | `nil`, `Nil`, `NIL`, `null`, `Null`, `NULL`, `none`, `None`, `NONE` | Artinya "tidak ada nilai" |
| List (daftar) | `[1, 2, 3]` | Kumpulan data berurutan (boleh koma di akhir: `[1, 2,]`) |
| Map (kamus) | `{ nama: "Budi", umur: 20 }` | Pasangan kunci dan nilai |

**Escape character** di dalam string:
- `\n` = baris baru
- `\t` = tab
- `\r` = carriage return
- `\0` = karakter null
- `\"` / `\'` = tanda kutip di dalam string
- `\\` = garis miring terbalik `\`
- `\$` = tanda dolar literal `$` (supaya tidak dianggap interpolasi)

### 4.3 Variabel & Aturan Wajib `${}`

Variabel adalah "kotak berlabel" untuk menyimpan data. Di Jasthon, kamu bebas menulis langsung, atau memakai `var` / `let`:

```jasthon
nama = "Budi"
var umur = 20
let kota = "Bandung"
```

**Aturan Penting Interpolasi String:**
- Untuk memasukkan nilai variabel atau hitungan ke dalam teks, **WAJIB pakai `${...}`**.
- Di luar teks, cukup tulis nama variabelnya langsung (`nama`).
- Sintaks lama `$nama` (tanpa kurung kurawal) **TIDAK DIPERBOLEHKAN** di Jasthon dan akan memberi pesan error supaya kode selalu rapi.

```jasthon
nama = "Siti"
umur = 19

print "Halo ${nama}, tahun depan umurmu ${umur + 1}!"   # BENAR!
print nama                                             # BENAR!
print "Harga buku: \$50"                               # BENAR! ($ literal)

# Contoh SALAH (akan error):
# print $nama
# print "Halo $nama"
```

**Pemisah banyak perintah dalam 1 baris:** gunakan titik koma `;` (opsional, hanya kalau mau menulis beberapa perintah sebaris):
```jasthon
a = 10; b = 20; print a + b
```

### 4.4 Output & Input

| Kata Kunci | Fungsi | Contoh |
| :--- | :--- | :--- |
| `print` | Menampilkan teks/nilai ke layar diikuti baris baru (juga bisa dipakai sebagai ekspresi: `x = print("hai")`) | `print "Halo"` atau `print("Halo", 123)` |
| `silent_print` | Menyimpan hasil cetak ke buffer (dipakai di dalam ekspresi `loop`) tanpa memenuhi layar | `hasil = loop 3 silent_print "A" end` |
| `input(pesan)` | Meminta user mengetik sesuatu di keyboard | `nama = input("Siapa namamu? ")` |
| `ask(pesan)` | Sinonim ramah dari `input` | `umur = ask("Berapa umurmu? ")` |

### 4.5 Semua Operator & Simbol

#### A. Aritmatika
| Operator | Arti | Contoh | Hasil |
| :--- | :--- | :--- | :--- |
| `+` | Tambah (atau gabung teks/list) | `5 + 3`, `"A" + "B"` | `8`, `"AB"` |
| `-` | Kurang / negatif | `10 - 4`, `-5` | `6`, `-5` |
| `*` | Kali (atau ulang teks/list) | `6 * 7`, `"ha" * 3` | `42`, `"hahaha"` |
| `/` | Bagi (selalu presisi desimal) | `5 / 2` | `2.5` |
| `%` | Sisa bagi (modulo) | `10 % 3` | `1` |
| `**` | Pangkat (asosiatif kanan) | `2 ** 3` | `8` |
| Unary `+` | Tanda positif | `+42` | `42` |

#### B. Penugasan (Assignment)
| Operator | Arti | Sama dengan |
| :--- | :--- | :--- |
| `=` | Simpan nilai | `x = 5` |
| `+=` | Tambah lalu simpan | `x = x + 5` |
| `-=` | Kurang lalu simpan | `x = x - 5` |
| `*=` | Kali lalu simpan | `x = x * 5` |
| `/=` | Bagi lalu simpan | `x = x / 5` |
| `%=` | Modulo lalu simpan | `x = x % 5` |

#### C. Perbandingan
| Operator | Arti | Contoh |
| :--- | :--- | :--- |
| `==` atau `is` | Sama dengan (mendukung *deep equality* untuk list & map!) | `x == 10`, `nama is "Budi"` |
| `!=`, `~=`, atau `is not` | Tidak sama dengan | `x != 5`, `x ~= 5`, `nama is not "Andi"` |
| `<` | Lebih kecil dari | `umur < 18` |
| `>` | Lebih besar dari | `nilai > 75` |
| `<=` | Lebih kecil atau sama dengan | `x <= 10` |
| `>=` | Lebih besar atau sama dengan | `nilai >= 80` |
| `in` | Apakah ada di dalam list / string / map? | `"a" in "apel"`, `2 in [1, 2, 3]` |
| `not in` | Apakah tidak ada di dalam koleksi? | `9 not in [1, 2, 3]` |

#### D. Logika
| Operator | Arti | Contoh |
| :--- | :--- | :--- |
| `and` / `&&` | DAN (benar jika keduanya benar) | `umur >= 17 and punya_sim` |
| `or` / `\|\|` | ATAU (benar jika salah satu benar) | `libur or sakit` |
| `not` / `!` / `~` | BUKAN (membalik benar ↔ salah) | `not hujan`, `!aktif` |

#### E. Operator Spesial Lainnya
| Operator | Arti | Contoh |
| :--- | :--- | :--- |
| `? :` | Ternary (if singkat 1 baris) | `status = umur >= 17 ? "Dewasa" : "Remaja"` |
| `..` | Rentang inklusif (ujung ikut) | `1..5` → `[1, 2, 3, 4, 5]` |
| `..<` | Rentang eksklusif (ujung tidak ikut) | `0..<5` → `[0, 1, 2, 3, 4]` |
| `=>` | Arrow lambda (fungsi ringkas) | `x => x * 2` |
| `\|>` | Pipe (oper nilai ke fungsi berikutnya) | `5 \|> kuadrat \|> tambah(10)` |
| `.` | Akses properti / method | `orang.nama`, `list.add("Apel")` |
| `[]` | List literal / ambil indeks / slice | `arr[0]`, `arr[-1]`, `arr[1:4]`, `arr[::-1]` |
| `()` | Kurung prioritas / panggil fungsi | `(2 + 3) * 4`, `sapa("Budi")` |
| `,` | Pemisah argumen/elemen (boleh trailing comma) | `[1, 2, 3,]` |
| `;` | Pemisah perintah dalam 1 baris | `x = 1; y = 2` |
| `:` | Pemisah key:value di Map, slice, ternary, atau case | `{ a: 1 }`, `s[0:3]` |

### 4.6 Percabangan

#### 1. `if`, `elif` / `elseif`, `else` / `otherwise`, `then`, `end`
Semua bentuk lama dari FasthonJIT **masih ada 100%**, ditambah `otherwise` sebagai alias ramah untuk `else`. Kata `then` bersifat opsional!

```jasthon
nilai = 85

if nilai >= 90
    print "Grade A"
elif nilai >= 80
    print "Grade B"
elseif nilai >= 70
    print "Grade C"
else
    print "Grade D"
end
```

#### 2. `if` sebagai Ekspresi (Langsung Disimpan ke Variabel)
```jasthon
# Multi-baris (wajib end):
status = if nilai >= 75
    "Lulus"
else
    "Belum Lulus"
end

# Satu baris (end opsional):
label = if nilai >= 75 then "Lulus" else "Ulang"
```

#### 3. `unless` (Kebalikan dari `if` — "Kecuali Jika")
```jasthon
hujan = false
unless hujan
    print "Yuk main di luar!"
otherwise
    print "Main di dalam rumah saja."
end
```

#### 4. `match` / `when` ... `case` ... `else` / `otherwise` ... `end`
Cocok untuk mengecek banyak kemungkinan nilai sekaligus!
```jasthon
hari = "Sabtu"

when hari
    case "Sabtu", "Minggu"
        print "Akhir pekan! Waktunya istirahat."
    case "Senin"
        print "Awal minggu, semangat!"
    otherwise
        print "Hari kerja biasa."
end
```

### 4.7 Perulangan

#### 1. `for` Numerik (dengan `,`, `to`, `step`, `..`, `..<`, dan `do` opsional)
```jasthon
for i = 1, 5 do
    print "Hitungan ${i}"
end

for j = 1 to 10 step 2 do
    print "Ganjil: ${j}"
end

for k = 10, 1, -2 do
    print "Mundur: ${k}"
end

for n in 1..5 do
    print "Range inklusif: ${n}"
end

for n in 0..<5 do
    print "Range eksklusif: ${n}"
end
```

#### 2. `for ... in` & `each ... in` (Iterasi List, String, Map, atau Koleksi Java)
```jasthon
buah = ["Apel", "Jeruk", "Mangga"]

each item in buah
    print "Saya suka ${item}"
end
```

#### 3. `loop` & `repeat N times` (Mengulang Sebanyak N Kali)
```jasthon
loop 3
    print "Halo!"
end

repeat 3 times
    print "Semangat belajar!"
end

# Loop sebagai ekspresi (menampung output silent_print):
teks = loop 3
    silent_print "Baris"
end
```

#### 4. `while` (Selama Kondisi Benar)
```jasthon
hitung = 1
while hitung <= 3
    print "Putaran ke-${hitung}"
    hitung += 1
end
```

#### 5. `repeat ... until` (Jalan Minimal 1 Kali Sampai Kondisi Benar)
```jasthon
angka = 0
repeat
    angka += 1
until angka >= 3
print "Selesai di angka ${angka}"
```

#### 6. `break` & `continue`
- `break`: langsung **keluar** dari perulangan saat ini.
- `continue`: **lewati** sisa kode di putaran ini, lanjut ke putaran berikutnya.

### 4.8 Fungsi, Lambda & Pipe Operator

Kamu boleh mendeklarasikan fungsi dengan **`fn`**, **`def`**, **`define`**, **`func`**, atau **`function`** — semuanya sama saja, pilih yang paling nyaman buat kamu!

- Mendukung **implicit return** (baris terakhir otomatis menjadi nilai balik)
- Mendukung **explicit `return`** (keluar lebih awal)
- Mendukung pemanggilan pakai kurung `tambah(10, 20)` maupun spasi `tambah 10 20` (untuk fungsi yang jumlah parameternya sudah dikenal)

```jasthon
define sapa(nama)
    return "Halo ${nama}!"
end

print sapa("Rina")

# Fungsi disimpan ke variabel (first-class function):
kali = fn(a, b) return a * b end
print kali(6, 7)   # 42

# Arrow Lambda (singkat & bersih!):
kuadrat = x => x * x
jumlah = (a, b) => a + b
kosong = () => "siap!"

# Pipe Operator (|>): mengalirkan hasil dari kiri ke kanan
hasil = 5 |> kuadrat |> jumlah(10)
print "Hasil pipe: ${hasil}"   # 35
```

### 4.9 List, Map, Indexing & Slicing

```jasthon
# List
angka = [10, 20, 30, 40, 50]
print angka[0]        # 10 (indeks pertama)
print angka[-1]       # 50 (indeks terakhir!)
print angka[1:4]      # [20, 30, 40] (slice)
print angka[::-1]     # [50, 40, 30, 20, 10] (balik urutan!)

angka[-1] = 99
push(angka, 100)      # tambah ke belakang
terakhir = pop(angka) # ambil & hapus elemen terakhir
print len(angka)      # jumlah elemen

# Map
profil = { nama: "Dina", umur: 21 }
print profil.nama
print profil["umur"]
profil["hobi"] = "Coding"
```

### 4.10 Objek & Class OOP

#### A. Objek Map Sederhana (`new`, `get`, `set`)
```jasthon
orang = new
set orang "nama" "Budi"
print get orang "nama"
print orang.nama
```

#### B. Class & Pewarisan (`class`, `extends`, `self`, `super`)
```jasthon
class Hewan
    kaki = 4
    fn init(nama)
        self.nama = nama
    end
    fn info()
        return "${self.nama} punya ${self.kaki} kaki"
    end
end

class Kucing extends Hewan
    fn init(nama)
        self.nama = nama
    end
    fn suara()
        return "${self.nama}: Meong!"
    end
end

miko = new Kucing("Miko")
print miko.info()     # Miko punya 4 kaki
print miko.suara()    # Miko: Meong!
```

### 4.11 Penanganan Error

Supaya program kamu tidak langsung "mati mendadak" saat ada kesalahan (misalnya membagi dengan nol atau input user bukan angka), gunakan `try ... catch ... finally ... end` dan `throw`:

```jasthon
define bagi(a, b)
    if b is 0
        throw "Tidak bisa membagi dengan nol!"
    end
    return a / b
end

try
    print bagi(10, 2)
    print bagi(10, 0)
catch err
    print "Oops! Terjadi error: ${err}"
finally
    print "Bagian finally selalu dijalankan."
end
```

Kerennya lagi, `try / catch` di Jasthon juga bisa menangkap **exception asli dari Java** (misal `NumberFormatException` atau `ArithmeticException`)!

### 4.12 Modul & Import

| Sintaks | Fungsi | Contoh |
| :--- | :--- | :--- |
| `use` / `import` / `include` / `require` | Memuat modul bawaan (`math`, `io`, `time`, `str`, `os`, `path`, `sys`, `json`, `net`, `http`, `gui`), file `.jsn`/`.fsn` buatan sendiri, atau class Java | `use math`, `import "kalkulator"` |
| `jimport` | Mengimpor class atau paket Java (mendukung `as` untuk alias dan `.*` wildcard) | `jimport java.util.ArrayList`, `jimport java.util.HashMap as JMap` |
| `from ... import ...` | Gaya Python untuk mengimpor satu atau beberapa class Java sekaligus | `from java.util import ArrayList, HashMap as JMap` |
| `jnew` | Membuat objek (instance) dari class Java secara eksplisit | `list = jnew ArrayList()` |
| `new NamaClass(...)` | Membuat objek dari class Jasthon atau class Java yang sudah diimpor | `m = new JMap()`, `k = new Kucing("Miko")` |

### 4.13 Perintah Khusus FasthonJIT

Keyword-keyword ini tetap didukung penuh agar kode `.fsn` kamu 100% kompatibel:

| Keyword | Fungsi | Contoh |
| :--- | :--- | :--- |
| `read` | Membaca seluruh isi file teks | `isi = read "catatan.txt"` |
| `write` | Menulis teks ke file | `write "catatan.txt" "Halo!"` |
| `send` | Mengirim HTTP POST ke URL | `send "http://example.com" "data=1"` |
| `app` | Judul aplikasi GUI (kompatibilitas FasthonJIT) | `app "Aplikasi Saya"` |
| `window` | Ukuran jendela GUI (kompatibilitas FasthonJIT) | `window 800 600` |
| `run` | Menjalankan lifecycle GUI (kompatibilitas FasthonJIT) | `run 1000` |

---

## 5. Kamus LENGKAP Fungsi Bawaan Global

Semua fungsi ini langsung bisa dipakai **tanpa `use`/`import`**:

| Fungsi | Penjelasan | Contoh |
| :--- | :--- | :--- |
| `int(x)` | Ubah ke bilangan bulat (`long`) | `int("42")` → `42` |
| `float(x)` | Ubah ke bilangan desimal (`double`) | `float("3.14")` → `3.14` |
| `str(x)` | Ubah nilai apa saja ke teks (`string`) | `str(100)` → `"100"` |
| `type(x)` | Lihat tipe data nilai (`int`, `float`, `bool`, `string`, `list`, `map`, `nil`) | `type(10)` → `"int"` |
| `len(x)` | Hitung panjang string, list, map, atau array Java | `len("Jasthon")` → `7` |
| `push(list, val)` | Tambah elemen ke akhir list | `push(buah, "Pisang")` |
| `pop(list)` | Ambil & hapus elemen terakhir list | `pop(buah)` |
| `lower(s)` *(alias: `to_lower`, `lowercase`, `kecil`)* | Ubah teks ke huruf kecil | `lower("HALO")` → `"halo"` |
| `upper(s)` *(alias: `to_upper`, `uppercase`, `kapital`)* | Ubah teks ke huruf besar | `upper("halo")` → `"HALO"` |
| `case_sensitive(a, b)` *(alias: `caseSensitive`)* | Bandingkan string dengan membedakan huruf besar/kecil | `case_sensitive("A", "a")` → `false` |
| `incase_sensitive(a, b)` *(alias: `incaseSensitive`, `iequals`)* | Bandingkan string tanpa peduli besar/kecil | `incase_sensitive("Admin", "admin")` → `true` |
| `input(prompt)` / `ask(prompt)` | Baca input teks dari pengguna | `input("Nama: ")` |
| `jclass(name)` | Ambil referensi class Java berdasarkan nama | `jclass("java.lang.Math")` |
| `jcall(obj, method, args...)` | Panggil method Java secara dinamis | `jcall(sb, "length")` |
| `jstatic(cls, method, args...)` | Panggil static method Java | `jstatic("java.lang.Math", "max", 3, 9)` |
| `jget(obj, field)` | Baca field Java | `jget(obj, "count")` |
| `jset(obj, field, val)` | Ubah nilai field Java | `jset(obj, "count", 5)` |
| `jcast(val, typeName)` | Cast nilai ke tipe Java (`int`, `long`, `double`, `float`, `short`, `byte`, `char`, `boolean`, `String`, dll.) | `jcast(5, "int")` |
| `jarray(typeName, elems...)` | Buat array Java asli bertipe | `jarray("int", 1, 2, 3)` |
| `jtype(val)` | Lihat nama class Java asli dari suatu objek | `jtype(sb)` → `"java.lang.StringBuilder"` |

---

## 6. Kamus LENGKAP Library Bawaan (Standard Modules)

Muat dengan `use <nama>` (atau `import <nama>`):

- **`io`**: `io.input`, `io.ask`, `io.print`, `io.read`, `io.write`, `io.append`, `io.write_lines`, `io.open` (dengan method `write`, `writeline`, `flush`, `close`)
- **`math`**: konstanta `pi`, `tau`, `e`, `inf`; fungsi `sqrt`, `abs`, `pow`, `floor`, `ceil`, `round`, `trunc`, `min`, `max`, `clamp`, `sin`, `cos`, `tan`, `asin`, `acos`, `atan`, `atan2`, `sinh`, `cosh`, `tanh`, `exp`, `log`, `log10`, `log2`, `degrees`, `radians`, `hypot`, `random`, `random_seed` (`seed`)
- **`time`**: `time.now` (ms), `time.time` (detik), `time.time_ns` (nanodetik), `time.sleep` (ms), `time.sleep_s` (detik), `time.format`
- **`str`** *(alias: `string`)*: `lower`, `upper`, `trim`, `split`, `join`, `replace`, `startswith`, `endswith`, `contains`, `find`, `case_sensitive`, `incase_sensitive`
- **`os`**: properti `name`, `sep`, `linesep`, `devnull`, `path`; fungsi `getcwd`, `listdir`, `mkdir`, `makedirs`, `remove`, `unlink`, `rmdir`, `rename`, `getenv`, `getpid`, `cpu_count`, `exit`, `system`, `popen`
- **`path`** *(juga `os.path`)*: `exists`, `isfile`, `isdir`, `getsize`, `join`, `basename`, `dirname`, `abspath`, `isabs`, `splitext`
- **`sys`**: `platform`, `version`, `argv`, `getpid`, `exit`, `stdout_write`, `stderr_write`
- **`json`**: `json.dumps` (`stringify`), `json.loads` (`parse`)
- **`net`** *(alias: `http`)*: `net.get(url)`, `net.send(url, payload)`

---

## 7. Interoperabilitas Java (Memanggil Library Java)

Karena Jasthon hidup di atas JVM, kamu bisa langsung memakai **seluruh library bawaan Java**!

```jasthon
from java.util import ArrayList, Collections, Base64
from java.math import BigDecimal
from java.time import LocalDate

# 1. Koleksi Java
buah = new ArrayList()
buah.add("Mangga")
buah.add("Apel")
Collections.sort(buah)
print "Terurut: ${buah}"

# 2. Angka finansial super akurat (BigDecimal)
total = new BigDecimal("0.1").add(new BigDecimal("0.2"))
print "0.1 + 0.2 = ${total.toString()}"   # 0.3

# 3. Tanggal & waktu modern (java.time)
print "Hari ini: ${LocalDate.now()}"

# 4. Panggil tanpa import juga bisa!
print "Akar 144 = ${java.lang.Math.sqrt(144)}"
```

---

## 8. Konverter 3 Arah: Jasthon ↔ FasthonJIT ↔ Java

Inilah salah satu fitur paling keren di Jasthon — kamu bisa mengubah kode antar 3 bahasa hanya dengan satu perintah, sambil menjaga library dan alur logikanya!

```bash
# Jasthon -> FasthonJIT
jasthon convert app.jsn --to fasthon -o app.fsn

# FasthonJIT -> Jasthon
jasthon convert app.fsn --to jasthon -o app.jsn

# Jasthon -> Java (bisa langsung dicompile dengan javac!)
jasthon convert app.jsn --to java -o App.java
javac App.java && java App

# Java -> Jasthon (import library Java tetap dipertahankan!)
jasthon convert App.java --to jasthon -o app.jsn

# Java -> FasthonJIT (otomatis melewati Jasthon)
jasthon convert App.java --to fasthon -o app.fsn
```

> Tips: Jika `-o` sudah punya ekstensi (`.fsn`, `.jsn`, `.java`), flag `--to` bahkan opsional karena Jasthon bisa mendeteksinya otomatis!

---

## 9. Perintah CLI & Mode Interaktif (REPL)

```bash
jasthon                         # Masuk ke REPL interaktif
jasthon app.jsn                 # Jalankan file Jasthon
jasthon app.fsn                 # Jalankan file FasthonJIT
jasthon -e 'print 2 + 2'        # Jalankan kode langsung 1 baris
jasthon check app.jsn           # Periksa sintaks tanpa menjalankan
jasthon convert ...             # Konversi Jasthon <-> FasthonJIT <-> Java
jasthon --version               # Lihat versi Jasthon & JVM
jasthon --help                  # Lihat bantuan perintah
```

Di dalam **REPL**, kamu juga punya perintah cepat:
- `:to-fsn <kode>` — ubah potongan kode Jasthon ke FasthonJIT
- `:to-jsn <kode>` — ubah potongan kode FasthonJIT ke Jasthon
- `:to-java <kode>` — ubah potongan kode Jasthon ke Java
- `:from-java <kode>` — ubah potongan kode Java ke Jasthon
- `exit` atau `quit` — keluar dari REPL

---

## 10. Tutorial Belajar Jasthon dari Nol Sampai Mengerti

Ayo kita belajar pelan-pelan! Setiap langkah cukup 2–3 baris kode.

### Pelajaran 1: Program Pertama ("Halo Dunia")
Buat file bernama `belajar.jsn`, lalu tulis:
```jasthon
print "Halo Dunia! Aku sedang belajar Jasthon."
```
Jalankan di terminal:
```bash
jasthon belajar.jsn
```
Selamat, kamu baru saja menulis dan menjalankan program pertamamu! 🎉

### Pelajaran 2: Menyimpan Data di Variabel
```jasthon
nama = "Raka"
umur = 17
suka_koding = true

print "Namaku ${nama}, umurku ${umur} tahun."
print "Suka koding? ${suka_koding}"
```
Ingat aturan emas Jasthon: di dalam `"..."` **selalu pakai `${nama}`**!

### Pelajaran 3: Berhitung & Mengambil Input Pengguna
```jasthon
nama = input("Siapa namamu? ")
tahun_lahir = int(input("Tahun lahir kamu: "))
umur = 2026 - tahun_lahir

print "Halo ${nama}, perkiraan umurmu sekarang ${umur} tahun!"
```
Perhatikan `int(...)` dipakai karena hasil `input(...)` selalu berupa teks, sehingga harus diubah ke angka dulu sebelum dikurangi.

### Pelajaran 4: Membuat Keputusan (`if` / `elif` / `else` / `unless`)
```jasthon
nilai = int(input("Masukkan nilai (0-100): "))

if nilai >= 90
    print "Luar biasa! Grade A"
elif nilai >= 75
    print "Bagus! Grade B"
else
    print "Tetap semangat, coba lagi ya!"
end
```

### Pelajaran 5: Mengulang Pekerjaan (`repeat ... times` & `each ... in`)
```jasthon
repeat 3 times
    print "Aku pasti bisa coding!"
end

teman = ["Budi", "Siti", "Andi"]
each nama in teman
    print "Halo teman: ${nama}"
end
```

### Pelajaran 6: Membungkus Logika dengan Fungsi (`define`)
```jasthon
define luas_persegi(sisi)
    return sisi * sisi
end

print "Luas sisi 5 = ${luas_persegi(5)}"
print "Luas sisi 10 = ${luas_persegi(10)}"
```

### Pelajaran 7: Merapikan Data dengan `class` & Mengamankan Error dengan `try / catch`
```jasthon
class Dompet
    saldo = 0
    fn isi(jumlah)
        self.saldo += jumlah
    end
    fn tarik(jumlah)
        if jumlah > self.saldo
            throw "Saldo tidak cukup!"
        end
        self.saldo -= jumlah
    end
end

d = new Dompet()
d.isi(50000)

try
    d.tarik(100000)
catch err
    print "Transaksi gagal: ${err}"
end

print "Sisa saldo: Rp ${d.saldo}"
```

### Pelajaran 8: Memakai Kekuatan Java!
```jasthon
from java.time import LocalDate
print "Tanggal hari ini dari Java: ${LocalDate.now()}"
```

---

## 11. Mini Proyek Akhir: Kalkulator Kasir Sederhana

Gabungkan semua yang sudah kamu pelajari menjadi satu program nyata:

```jasthon
from java.math import BigDecimal

define hitung_total(harga_list)
    total = new BigDecimal("0")
    each harga in harga_list
        total = total.add(new BigDecimal(str(harga)))
    end
    return total
end

keranjang = []
print "=== KASIR SEDERHANA JASTHON ==="

while true
    item = input("Masukkan harga barang (atau ketik 'selesai'): ")
    if lower(item) is "selesai"
        break
    end
    try
        angka = new BigDecimal(item)
        push(keranjang, angka.toString())
        print "Ditambahkan: Rp ${angka.toString()}"
    catch err
        print "Input harus angka ya! Coba lagi."
    end
end

total = hitung_total(keranjang)
print "--------------------------------"
print "Jumlah barang : ${len(keranjang)}"
print "Total belanja : Rp ${total.toString()}"
print "Terima kasih sudah berbelanja!"
```

---

## 12. Penutup

Selamat! Kalau kamu sudah membaca sampai sini (apalagi sambil mencoba contoh-contohnya), artinya kamu sudah mengenal **seluruh dasar hingga fitur keren Jasthon** — mulai dari mencetak `"Halo Dunia"`, memakai `if`/`elif`/`else`/`unless`, perulangan, fungsi, class OOP, menangani error, memanggil library Java asli, sampai mengonversi kode antara **Jasthon ↔ FasthonJIT ↔ Java**.

Satu pesan kecil untuk kamu yang baru mulai belajar: **jangan takut salah dan jangan takut melihat pesan error.** Error itu bukan tanda kamu gagal — justru itu petunjuk dari komputer supaya kode kamu bisa jadi lebih baik. Cobalah sedikit demi sedikit, ubah angka atau teks di contoh-contoh di atas, dan lihat apa yang terjadi!

Kalau kamu menemukan bug, punya ide fitur baru, atau ingin ikut berkontribusi, silakan mampir ke repository resmi:
- **GitHub Jasthon**: https://github.com/sunandar3221/jasthon
- **GitHub FasthonJIT**: https://github.com/sunandar3221/fasthonjit
- **Lisensi**: Mozilla Public License 2.0 (MPL-2.0)

Selamat berkarya dan selamat ngoding dengan **Jasthon**! 🚀
