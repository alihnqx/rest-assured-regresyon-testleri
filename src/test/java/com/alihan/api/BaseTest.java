package com.alihan.api;

// Rest Assured'ın ana sınıfı: genel ayarlar (base URI, loglama) buradan yapılır
import io.restassured.RestAssured;
// İstek (request) ve cevap (response) için ortak ayar şablonları oluşturan sınıflar
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.builder.ResponseSpecBuilder;
// JSON, XML gibi içerik tiplerini temsil eden sabitler
import io.restassured.http.ContentType;
// Oluşturulan ortak istek/cevap ayarlarının tipleri
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;
// JUnit 5: sınıftaki testlerden önce BİR KEZ çalışacak metodu işaretler
import org.junit.jupiter.api.BeforeAll;

import java.util.Locale;
import java.util.concurrent.TimeUnit;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.lessThan;

/**
 * TÜM TEST SINIFLARININ ORTAK AYARLARI (temel sınıf)
 *
 * PostsGetTest ve PostsCreateTest bu sınıftan türer (extends BaseTest).
 *
 * Neden böyle bir temel sınıf kullandık?
 *  - Servis adresi, header'lar, loglama ve süre limiti TEK bir yerde tanımlanır.
 *  - Servis adresi değişirse sadece burayı değiştirmek yeterlidir (bakım kolaylığı).
 *  - Her testte aynı kodu tekrar yazmayız (DRY: Don't Repeat Yourself prensibi).
 */
public abstract class BaseTest {

    // ===================== AYARLAR =====================

    /**
     * Test edilen servisin adresi.
     * Varsayılan: JSONPlaceholder (herkese açık, ücretsiz örnek REST API).
     * İstenirse çalıştırırken -DbaseUrl=https://baska-adres.com ile değiştirilebilir
     * (ör. aynı testleri test ortamına veya canlı ortama koşmak için).
     */
    protected static final String BASE_URL =
            System.getProperty("baseUrl", "https://jsonplaceholder.typicode.com");

    /**
     * Kabul edilen en uzun cevap süresi (milisaniye).
     * Ödevdeki "x süre altında cevap dönüldüğünün kontrolü" maddesi bu limitle yapılır.
     * Varsayılan 3000 ms = 3 saniye. -DmaxResponseTimeMs=1500 gibi değiştirilebilir.
     */
    protected static final long MAX_RESPONSE_TIME_MS =
            Long.parseLong(System.getProperty("maxResponseTimeMs", "3000"));

    // ===================== TEST VERİLERİ =====================
    // Beklenen değerler tek yerde tutulur; servis verisi değişirse sadece burası güncellenir.

    /** /posts adresinde toplam 100 kayıt vardır. */
    protected static final int TOTAL_POST_COUNT = 100;

    /** Her kullanıcının (userId) 10 postu vardır. */
    protected static final int POSTS_PER_USER = 10;

    /** Serviste olmayan bir id: negatif testte 404 beklemek için kullanılır. */
    protected static final int NON_EXISTING_POST_ID = 99999;

    /** JSONPlaceholder yeni oluşturulan kayda her zaman 101 id'sini verir. */
    protected static final int EXPECTED_NEW_POST_ID = 101;

    // ===================== ORTAK ŞABLONLAR =====================

    /** Her istekte kullanılan ortak ayarlar (adres, içerik tipi). */
    protected static RequestSpecification requestSpec;

    /** Her cevapta yapılan ortak kontroller (JSON dönmeli, süre limiti aşılmamalı). */
    protected static ResponseSpecification responseSpec;

    /**
     * @BeforeAll: Bu metot, test sınıfındaki testler başlamadan önce BİR KEZ çalışır.
     * Tüm ortak hazırlık burada yapılır.
     */
    @BeforeAll
    static void setUpSpecs() {
        /*
         * BULUNAN HATA 3 – "Türkçe İ problemi":
         * Türkçe Windows'ta 404 testi "HttpResponseException: status code: 404" ile düşüyordu.
         * Kök neden: Rest Assured 404 cevabını işleyecek kodu "failure" adıyla kaydedip
         * "FAILURE".toLowerCase() ile arıyor. Türkçe dil ayarında bu "faılure" (noktasız ı)
         * oluyor, isimler eşleşmiyor ve işleyici bulunamıyor.
         * Düzeltme: Testler bilgisayarın dilinden bağımsız, sabit bir dil ayarıyla çalışır.
         */
        Locale.setDefault(Locale.ROOT);

        // Rest Assured'a hangi servise istek atacağını söylüyoruz
        RestAssured.baseURI = BASE_URL;

        // Bir test başarısız olursa, isteğin ve cevabın tamamı konsola yazılır.
        // Böylece hatanın nedenini görmek (hata analizi) kolaylaşır.
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();

        // ORTAK İSTEK ŞABLONU: her istek bu ayarlarla gider
        requestSpec = new RequestSpecBuilder()
                .setBaseUri(BASE_URL)             // istek adresi
                .setContentType(ContentType.JSON) // gönderdiğimiz veri JSON formatında
                .setAccept(ContentType.JSON)      // cevabı JSON olarak istiyoruz
                .build();

        // ORTAK CEVAP ŞABLONU: her cevapta bu kontroller otomatik yapılır
        responseSpec = new ResponseSpecBuilder()
                .expectContentType(ContentType.JSON)  // cevap JSON olmalı
                .expectResponseTime(lessThan(MAX_RESPONSE_TIME_MS), TimeUnit.MILLISECONDS) // süre kontrolü
                .build();

        // Ölçüm yapılmayan ısınma isteği (açıklaması aşağıda)
        warmUp();
    }

    /**
     * Isınma (warm-up) isteği.
     *
     * BULUNAN HATA 2 – Ara sıra düşen (flaky) süre testi:
     * Sınıfın İLK isteği bazen 4000+ ms sürüp süre kontrolüne takılıyordu.
     * Kök neden: İlk istek DNS çözümleme + TLS (https) el sıkışması + bağlantı kurulumunu da
     * süreye katıyor; sonraki istekler 300-900 ms. Yani servis yavaş değildi, ölçüm yanıltıyordu.
     * Düzeltme: Testlerden önce bir kez bağlantı kurulur; bu istekte süre ölçülmez.
     * (Süre limitini gevşetmedik, çünkü o zaman gerçek yavaşlamaları kaçırırdık.)
     */
    private static void warmUp() {
        try {
            given().spec(requestSpec).when().get("/posts/1");
        } catch (Exception ignored) {
            // Isınma başarısız olsa bile asıl testler gerçek hatayı zaten raporlayacak.
        }
    }
}
