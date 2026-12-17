# Library Index System

Java ile yazılmış, disk tabanlı bir kütüphane kayıt sistemi (BMI3241 dosya organizasyonu dersi projesi).
Sabit uzunluklu veri dosyası, primary ve secondary indeksler, ekle/güncelle/sil ve benchmark içerir.

```
books_dataset.txt -> data.bin (256 byte'lık kayıtlar)
  primary.idx   id -> RRN
  title.hash    title -> [id]
  author.hash   author -> [id]
  genre.idx     genre -> [id]
```

## Ekip
| Kişi | Modül |
|------|-------|
| Burak Maydan | Depolama, parser, veri yükleme |
| Reyhan Gökmen | İndeksler (hash, primary, genre) |
| Ömer Semih Uzun | CRUD, komut satırı arayüzü, benchmark, rapor |

## Çalıştırma (Windows, JDK gerekir)
```
compile.bat
run.bat
```
Veri seti (`books_dataset.txt`) repoya dahil değildir; proje klasörünün bir üstüne koyulur.

## Ölçümler
`benchmark/benchmark_results.csv` dosyasında 10 bin ve 100 bin kayıt için sonuçlar vardır.
