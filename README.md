# Jasthon (`.jsn` / `.jas`)

**Jasthon** adalah bahasa pemrograman berbasis **JVM (Java Virtual Machine)** yang diturunkan langsung dari [FasthonJIT](https://github.com/sunandar3221/fasthonjit) dengan interoperabilitas **library Java penuh**, sintaks baru yang tetap bersih dan mudah dipelajari, serta **konverter dua arah** (bidirectional transpiler) antara **Jasthon ↔ FasthonJIT**.

Proyek ini dilisensikan di bawah **Mozilla Public License 2.0 (MPL-2.0)** — sama seperti FasthonJIT.

---

## Fitur Utama

- **100% Kompatibel dengan FasthonJIT**: Menjalankan berkas `.fsn`, `.eas`, `.jsn`, dan `.jas` langsung menggunakan runtime yang sama (`if`/`elif`/`else`/`end`, `for`, `for-in`, `repeat..until`, `loop`, `while`, `match/case`, `slice`, `range`, `map`, `list`, string interpolation `${var}`, multi-style comments, trailing commas, `~=`, dll.).
- **Berbasis JVM + Interop Library Java Penuh**:
  - `jimport java.util.ArrayList` atau `jimport java.util.HashMap as JMap` (atau wildcard `jimport java.util.*`).
  - `jnew ArrayList()` / `new JMap()` / `jnew StringBuilder("halo")`.
  - Pemanggilan static langsung tanpa import: `java.lang.Math.sqrt(144)`, `java.lang.Integer.parseInt("42")`, `java.time.LocalDate.now().getYear()`.
  - Builtin helper: `jclass`, `jcall`, `jstatic`, `jget`, `jset`, `jcast`, `jarray`, `jtype`.
  - Resolusi overload otomatis & konversi tipe mulus antara Jasthon dan Java.
- **Sintaks Baru yang Tetap Simpel (Tanpa `{}`/`:`/`;` Wajib)**:
  - **OOP Class**: `class Nama [extends Induk] ... end` dengan `init(...)`, `self`, dan `super`.
  - **Error Handling**: `try ... catch err ... finally ... end` dan `throw "pesan"` (bisa menangkap exception Java juga!).
  - **Arrow Lambda**: `x => x * x`, `(a, b) => a + b`, `() => "halo"`.
  - **Pipe Operator**: `5 |> kuadrat |> tambah_sepuluh`.
- **Konverter Dua Arah (`jasthon convert`)**:
  - **Jasthon → FasthonJIT**: Menurunkan fitur baru Jasthon menjadi kode `.fsn` yang valid!
    - `x => x * x` → `fn(x) return x * x end`
    - `5 |> kuadrat |> tambah_sepuluh` → `tambah_sepuluh(kuadrat(5))`
    - `class Pengguna ... end` → fungsi factory `fn Pengguna(...)` dengan `self = new`
    - `java.lang.Math.sqrt(144)` → `math.sqrt(144)` (+ otomatis menyisipkan `use math`)
    - `jnew ArrayList()` → `[]`, `new HashMap()` → `new`, `jnew StringBuilder(s)` → `str(s)`
    - `try/catch/finally` & `throw` → blok FasthonJIT yang tetap valid secara sintaks
  - **FasthonJIT → Jasthon**: Mengonversi kode `.fsn` ke format Jasthon `.jsn` yang rapi dan siap diperluas dengan library Java.
- **Standard Library Lengkap (Parity FasthonJIT)**: `io`, `math`, `time`, `str`, `os`, `path`, `sys`, `json`, `net`/`http`.
- **Interactive REPL**: Lengkap dengan perintah cepat `:to-fsn <kode>` dan `:to-jsn <kode>`.

---

## Persyaratan

- **Java 21+** (`java` & `javac`)
- **Make** (opsional, bisa juga pakai `./build.sh`)

---

## Build & Instalasi

```bash
# Build jasthon.jar
make jar
# atau:
./build.sh

# Jalankan seluruh pengujian
make test

# Install global ke /usr/local/bin/jasthon (Linux/macOS)
sudo make install
```

Di Windows, gunakan `jasthon.bat` setelah melakukan build.

---

## Penggunaan CLI

```bash
# Masuk ke interactive REPL
./jasthon

# Menjalankan skrip Jasthon atau FasthonJIT
./jasthon examples/hello.jsn
./jasthon examples/java_interop.jsn
./jasthon examples/oop_and_try.jsn
./jasthon examples/shared.fsn

# Evaluasi langsung
./jasthon -e 'print java.lang.Math.sqrt(144)'

# Validasi sintaks tanpa eksekusi
./jasthon check examples/hello.jsn

# Konversi Jasthon -> FasthonJIT
./jasthon convert examples/hello.jsn --to fasthon -o hello.fsn

# Konversi FasthonJIT -> Jasthon
./jasthon convert examples/shared.fsn --to jasthon -o shared.jsn

# Tampilkan versi & bantuan
./jasthon --version
./jasthon --help
```

---

## Contoh Kode

### 1. Interop Java (`examples/java_interop.jsn`)
```jasthon
jimport java.util.ArrayList
jimport java.util.Collections
jimport java.util.HashMap as JMap

buah = jnew ArrayList()
buah.add("Mangga")
buah.add("Apel")
buah.add("Jeruk")
Collections.sort(buah)
print "Buah terurut: ${buah}"

skor = new JMap()
skor.put("Siti", 98)
print "Skor Siti: ${skor.get('Siti')}"

print "Akar 144: ${java.lang.Math.sqrt(144)}"
```

### 2. Class, Lambda, Pipe & Try/Catch
```jasthon
kuadrat = x => x * x
tambah_sepuluh = x => x + 10
print 5 |> kuadrat |> tambah_sepuluh  # 35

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

try
    u = new Pengguna("Budi", "Developer")
    print u.sapa()
catch err
    print "Error: ${err}"
finally
    print "Selesai"
end
```

---

## Struktur Proyek

```
jasthon/
├── LICENSE                         # Mozilla Public License 2.0 (MPL-2.0)
├── Makefile                        # Build, test, install, clean
├── build.sh                        # Script build standalone
├── jasthon / jasthon.bat           # Launcher CLI
├── src/main/java/dev/jasthon/
│   ├── Main.java                   # CLI (run, repl, convert, check, -e)
│   ├── Lexer.java                  # Lexer FasthonJIT + Jasthon
│   ├── Parser.java                 # Recursive-descent parser
│   ├── AST.java                    # Sealed AST nodes (Java 21 records)
│   ├── Interpreter.java            # Runtime JVM
│   ├── JavaInterop.java            # Reflection & overload resolution engine
│   ├── Converter.java              # Konverter dua arah Jasthon <-> FasthonJIT
│   ├── StdLib.java                 # Standard library FasthonJIT + helper Java
│   ├── Diagnostic.java             # Diagnostik error + saran typo
│   └── Repl.java                   # Interactive REPL
├── examples/                       # Contoh skrip .jsn & .fsn
└── tests/                          # Suite pengujian otomatis
```

---

## Lisensi

Dirilis di bawah **Mozilla Public License Version 2.0 (MPL-2.0)**. Lihat berkas [`LICENSE`](LICENSE).
Berdasarkan [FasthonJIT](https://github.com/sunandar3221/fasthonjit) oleh `sunandar3221`.
