# Jasthon (`.jsn` / `.jas`)

**Jasthon** adalah bahasa pemrograman berbasis **JVM (Java Virtual Machine)** yang diturunkan dari [FasthonJIT](https://github.com/sunandar3221/fasthonjit) dengan:
- **Sintaks super mudah dibaca & ramah pemula** (tanpa kurung kurawal `{}` / titik koma `;` wajib)
- **Aturan variabel tegas**: **WAJIB pakai `${variabel}`** di dalam string (sintaks warisan `$variabel` tanpa kurung kurawal dilarang dan akan menampilkan pesan error jelas!)
- **Interop Library Java penuh** (panggil `ArrayList`, `HashMap`, `BigDecimal`, `LocalDate`, `Base64`, `MessageDigest`, `Pattern`, `Files`, dll. langsung!)
- **Konverter 3 arah** (**Jasthon ↔ FasthonJIT ↔ Java**) sehingga kode bisa diubah bolak-balik dengan library tetap terjaga

> **Baru belajar coding?** Baca panduan lengkap & super ramah pemula di **[DOKUMENTASI.md](DOKUMENTASI.md)**!

Proyek ini dilisensikan di bawah **Mozilla Public License 2.0 (MPL-2.0)** — sama seperti FasthonJIT.

---

## Panduan Instalasi (Windows, macOS, Linux, Android)

Jasthon membutuhkan **Java 21+** (`java`). Seluruh paket rilis otomatis dibangun oleh **GitHub Actions** untuk **Windows**, **macOS**, **Linux**, dan **Android (Termux)**.

### 1. Windows (PowerShell)

1. Pasang Java 21 (jika belum ada):
   ```powershell
   winget install EclipseAdoptium.Temurin.21.JDK
   ```
2. Jalankan installer 1-baris di PowerShell:
   ```powershell
   irm https://raw.githubusercontent.com/sunandar3221/jasthon/main/install.ps1 | iex
   ```
3. Buka PowerShell/CMD baru, lalu verifikasi:
   ```powershell
   jasthon --version
   ```
4. *Opsi manual*: Unduh **`jasthon-windows-x64.zip`** dari [GitHub Releases](https://github.com/sunandar3221/jasthon/releases/latest), ekstrak, lalu jalankan `jasthon.bat`.

---

### 2. macOS

1. Pasang Java 21 (jika belum ada, menggunakan Homebrew):
   ```bash
   brew install openjdk@21
   ```
2. Jalankan installer 1-baris:
   ```bash
   curl -fsSL https://raw.githubusercontent.com/sunandar3221/jasthon/main/install.sh | bash
   ```
3. Verifikasi instalasi:
   ```bash
   jasthon --version
   ```
4. *Opsi manual*: Unduh **`jasthon-macos.tar.gz`** dari [GitHub Releases](https://github.com/sunandar3221/jasthon/releases/latest), ekstrak, lalu jalankan `./jasthon`.

---

### 3. Linux (Ubuntu / Debian / Arch / Fedora / WSL)

1. Pasang Java 21 (jika belum ada):
   ```bash
   # Ubuntu / Debian
   sudo apt update && sudo apt install openjdk-21-jre -y

   # Fedora
   sudo dnf install java-21-openjdk -y

   # Arch Linux
   sudo pacman -S jre21-openjdk
   ```
2. Jalankan installer 1-baris:
   ```bash
   curl -fsSL https://raw.githubusercontent.com/sunandar3221/jasthon/main/install.sh | bash
   ```
3. Verifikasi instalasi:
   ```bash
   jasthon --version
   ```
4. *Opsi manual*: Unduh **`jasthon-linux.tar.gz`** dari [GitHub Releases](https://github.com/sunandar3221/jasthon/releases/latest), ekstrak, lalu jalankan `./jasthon`.

---

### 4. Android (Termux)

1. Buka aplikasi **Termux** dan pasang OpenJDK 21 + `curl`:
   ```bash
   pkg update && pkg install openjdk-21 curl -y
   ```
2. Jalankan installer 1-baris (tidak perlu root!):
   ```bash
   curl -fsSL https://raw.githubusercontent.com/sunandar3221/jasthon/main/install.sh | bash
   ```
3. Verifikasi & coba jalankan skrip pertama Anda:
   ```bash
   jasthon --version
   echo 'nama = "Android Termux"' > halo.jsn
   echo 'print "Halo dari ${nama}!"' >> halo.jsn
   jasthon halo.jsn
   ```

---

### 5. Build dari Source Code (Developer)

```bash
git clone https://github.com/sunandar3221/jasthon.git
cd jasthon
make jar      # atau ./build.sh
make test     # jalankan seluruh pengujian
sudo make install
```

---

## Aturan Variabel: WAJIB `${}` (Tanpa Warisan `$var`)

Di Jasthon, sintaks lama `$nama` (tanpa kurung kurawal) **sudah dihapus** agar kode bersih dan tidak membingungkan:

```jasthon
nama = "Budi"

# BENAR:
print "Halo ${nama}!"
print nama
print "Harga: \$50"       # Gunakan \$ jika ingin menulis simbol dolar biasa

# SALAH (akan menampilkan SyntaxError yang jelas):
# print $nama
# print "Halo $nama"
```

---

## Sintaks Baru yang Ramah Pemula

Jasthon menambahkan kata kunci yang mudah dibaca seperti kalimat bahasa Inggris sehari-hari (semua tetap bisa dikonversi ke FasthonJIT!):

```jasthon
# 1. Import library Java gaya Python
from java.util import ArrayList, HashMap as JMap

daftar = new ArrayList()
daftar.add("Apel")
daftar.add("Mangga")

# 2. Loop yang gampang dibaca: each ... in ... end
each buah in daftar
    print "Buah: ${buah}"
end

# 3. Ulangi N kali: repeat N times ... end
repeat 3 times
    print "Semangat belajar!"
end

# 4. Perbandingan alami: is / is not
nama = "Budi"
if nama is "Budi"
    print "Halo Budi!"
otherwise
    print "Siapa kamu?"
end

# 5. 'unless' (kebalikan dari 'if')
hujan = false
unless hujan
    print "Cuaca cerah, yuk jalan!"
end

# 6. 'when ... case ... otherwise ... end'
hari = "Sabtu"
when hari
    case "Sabtu", "Minggu"
        print "Akhir pekan!"
    otherwise
        print "Hari kerja"
end

# 7. 'define' untuk fungsi yang jelas + Arrow Lambda & Pipe
define tambah(a, b)
    return a + b
end

kuadrat = x => x * x
print 5 |> kuadrat |> tambah(10)   # 35

# 8. Class OOP sederhana
class Pengguna
    aktif = true
    fn init(nama, peran)
        self.nama = nama
        self.peran = peran
    end
    fn sapa()
        return "Halo, saya ${self.nama} (${self.peran})"
    end
end

# 9. Try / Catch / Finally / Throw (bisa menangkap exception Java!)
try
    u = new Pengguna("Budi", "Developer")
    print u.sapa()
catch err
    print "Terjadi error: ${err}"
finally
    print "Selesai!"
end
```

---

## Penggunaan CLI & Konverter Dua Arah

```bash
# Masuk ke interactive REPL
jasthon

# Jalankan file Jasthon atau FasthonJIT
jasthon app.jsn
jasthon app.fsn

# Evaluasi langsung
jasthon -e 'print java.lang.Math.sqrt(144)'

# Cek sintaks tanpa menjalankan
jasthon check app.jsn

# Konversi Jasthon -> FasthonJIT
jasthon convert app.jsn --to fasthon -o app.fsn

# Konversi FasthonJIT -> Jasthon
jasthon convert app.fsn --to jasthon -o app.jsn
```

---

## Lisensi

Dirilis di bawah **Mozilla Public License Version 2.0 (MPL-2.0)**. Lihat berkas [`LICENSE`](LICENSE).
Berdasarkan [FasthonJIT](https://github.com/sunandar3221/fasthonjit) oleh `sunandar3221`.
