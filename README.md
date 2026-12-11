# Rest Assured ile Servis Otomatik Regresyon Testleri

**Ders:** Yazılım Test Mühendisliği — Kapadokya Üniversitesi
**Hazırlayan:** Alihan Şimşek (24111003)
**Test edilen servis:** [JSONPlaceholder](https://jsonplaceholder.typicode.com) (ücretsiz, herkese açık örnek REST API)
**Geliştirme ortamı:** IntelliJ IDEA

Bu proje, bir REST servisinin her değişiklikten sonra hâlâ doğru çalıştığını kontrol eden
**otomatik regresyon testlerini** içerir. Testler **Java + Maven + JUnit 5 + Rest Assured** ile yazılmıştır.

## Ödev gereksinimleri ve karşılıkları

| Gereksinim | Nerede? |
|---|---|
| En az bir istek atılması | 2 test sınıfı, 11 test metodu, 15 test çalışması |
| Status code kontrolü | Her testte `.statusCode(200 / 201 / 404)` |
| Response body içinde beklenen değer kontrolü | `.body("id", equalTo(1))`, `everyItem(...)`, JSON şeması |
| X süre altında cevap kontrolü | `BaseTest` → `expectResponseTime(lessThan(3000 ms))` + testlerde `.time(...)` |
| GET örneği | `PostsGetTest` |
| POST örneği + request body | `PostsCreateTest` (POJO, Map ve CSV verisiyle JSON body) |
| Public GitHub reposu | bu repo |
| Sunum dosyası repoda | `docs/Sunum.pptx` |

## Proje yapısı

```
rest-assured-regresyon-testleri/
├── .github/workflows/api-tests.yml   # GitHub Actions: her push'ta ve her gün testler otomatik koşar
├── docs/
│   ├── Sunum.pptx                    # ders sunumu
│   └── Proje_Odevi_Tanimi.pdf        # ödev tanımı
├── src/test/java/com/alihan/api/
│   ├── BaseTest.java                 # ortak ayarlar: adres, request/response spec, süre limiti
│   ├── Post.java                     # /posts kaynağının Java modeli (POJO)
│   ├── PostsGetTest.java             # GET testleri (7 test metodu, 9 çalışma)
│   └── PostsCreateTest.java          # POST testleri (4 test metodu, 6 çalışma)
├── src/test/resources/schemas/
│   └── post-schema.json              # cevabın uyması gereken JSON şeması (sözleşme testi)
├── .gitignore
├── pom.xml                           # bağımlılıklar: rest-assured, junit-jupiter, hamcrest, jackson
└── README.md
```

## Çalıştırma (IntelliJ IDEA)

Gerekenler: **IntelliJ IDEA** ve **JDK 11 veya üstü** (17 / 21 de olur). Maven, IntelliJ'in içinde hazır gelir.

1. IntelliJ IDEA → **File → Open** → bu klasörü seç.
2. Sağ altta "Load Maven Project" çıkarsa tıkla (kütüphaneler otomatik iner).
3. Sağ kenardaki **Maven** panelini (m simgesi) aç → **Lifecycle → test**'e çift tıkla.
4. Beklenen sonuç: `Tests run: 15, Failures: 0, Errors: 0` — `BUILD SUCCESS`

Alternatif: sol taraftaki yeşil `src/test/java` klasörüne sağ tık → **Run 'All Tests'**.

Komut satırından da çalışır (Maven kuruluysa):

```bash
mvn test                              # tüm testler
mvn test -Dgroups=smoke               # sadece hızlı "smoke" testleri
mvn test -DmaxResponseTimeMs=1500     # süre limitini değiştirme
mvn test -DbaseUrl=https://...        # başka bir ortama koşma
```

Raporlar: `target/surefire-reports/`

## Test senaryoları

### GET — `PostsGetTest`
| # | Senaryo | Kontroller |
|---|---|---|
| 1 | Tüm postları listele | 200, 100 kayıt, tüm id'ler dolu, süre < 3 sn |
| 2 | Tek post getir (id=1) | 200, id/userId/title/body değerleri |
| 3 | JSON şema doğrulama | cevap `post-schema.json` ile uyumlu |
| 4 | Parametreli: id = 1, 50, 100 | her birinde dönen id doğru |
| 5 | `?userId=1` filtresi | 10 kayıt, hepsinin userId'si 1 |
| 6 | Cevabı Java nesnesine çevirme | `Post` nesnesi alanları doğru |
| 7 | **Negatif:** olmayan id (99999) | 404, boş gövde `{}` |

### POST — `PostsCreateTest`
| # | Senaryo | Kontroller |
|---|---|---|
| 1 | POJO body ile post oluştur | 201, id=101, gönderilen alanlar geri döndü, süre |
| 2 | Şema + nesneye çevirme | 201, şema uyumu, alanlar eşit |
| 3 | Map body ile post oluştur | 201, id dolu, title/body doğru |
| 4 | Veri güdümlü (CSV, 3 satır) | her satır için 201 ve doğru userId/title |

## Geliştirme sırasında bulunan ve düzeltilen hatalar

| # | Belirti | Kök neden | Düzeltme |
|---|---|---|---|
| 1 | `Expected status code <200> but was <201>` | POST testinde yanlış beklenen değer yazılmıştı; yeni kayıt oluşturulunca REST'te doğru cevap 201 Created | Beklenen değer 201 yapıldı |
| 2 | Süre testi ara sıra düşüyordu (4037 ms > 3000 ms) | İlk istek DNS + TLS bağlantı kurulumunu da süreye katıyordu | `BaseTest`'e ölçülmeyen ısınma (warm-up) isteği eklendi |
| 3 | Türkçe Windows'ta 404 testi `HttpResponseException` ile düşüyordu | "Türkçe İ problemi": `"FAILURE".toLowerCase()` → `"faılure"`, Rest Assured 404 işleyicisini bulamıyordu | `Locale.setDefault(Locale.ROOT)` + `pom.xml` argLine ile dil sabitlendi |

## Kullanılan iyi pratikler

- **Given / When / Then** yapısı → testler okunabilir
- **BaseTest** ile ortak ayarlar tek yerde (DRY, bakım kolaylığı)
- **Request/Response Specification** → tekrar eden kontroller tek satır
- **Veri güdümlü testler** (`@ParameterizedTest`) → aynı test, farklı verilerle
- **Pozitif + negatif** senaryolar
- **JSON Schema** ile sözleşme (contract) testi
- **Etiketler** (`@Tag("smoke")`, `@Tag("negative")`) → istenen grubu koşturabilme
- Hata olursa istek/cevap otomatik loglanır
- Dil ayarı sabit (`Locale.ROOT`): bilgisayarın dilinden bağımsız çalışır
- **CI (GitHub Actions)** → her değişiklikte regresyon otomatik koşar
- Kodun tamamında Türkçe açıklama satırları

## Not
JSONPlaceholder sahte bir servistir: POST ile gönderilen veri gerçekten kaydedilmez,
ancak servis gövdeyi `id: 101` ekleyerek geri döndürür. Testler bu davranışa göre yazılmıştır.
