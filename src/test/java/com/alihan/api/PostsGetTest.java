package com.alihan.api;

import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.concurrent.TimeUnit;

import static io.restassured.RestAssured.given;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GET İSTEKLERİ İÇİN REGRESYON TESTLERİ
 *
 * GET = servisten veri OKUMA isteği.
 *
 * Her test üç bölümden oluşur (Given - When - Then):
 *   given() -> HAZIRLIK : isteğin ayarları (adres, parametreler, header'lar)
 *   when()  -> EYLEM    : isteği gönder (get, post ...)
 *   then()  -> KONTROL  : cevabı doğrula (status code, body, süre)
 *
 * Bu sınıf BaseTest'ten türediği için ortak ayarlar (requestSpec, responseSpec,
 * süre limiti, test verileri) otomatik olarak gelir.
 */
@DisplayName("GET /posts regresyon testleri")
class PostsGetTest extends BaseTest {

    /**
     * TEST 1: Tüm postları listeleme
     * Ödevdeki üç kontrolün üçü de bu testte açıkça görülür:
     * status code + body içinde beklenen değer + süre.
     */
    @Test
    @Tag("smoke") // "smoke" = en temel, hızlı kontrol testleri grubu
    @DisplayName("Tüm postlar listelenir: 200, 100 kayıt, süre limiti")
    void getAllPosts_returns200AndHundredPosts() {
        given()
                .spec(requestSpec)                     // ortak istek ayarlarını kullan
        .when()
                .get("/posts")                         // GET https://jsonplaceholder.typicode.com/posts
        .then()
                .spec(responseSpec)                    // ortak kontroller: JSON + süre limiti
                .statusCode(200)                       // 1) STATUS CODE: 200 OK olmalı
                .body("size()", equalTo(TOTAL_POST_COUNT)) // 2) BODY: listede 100 kayıt olmalı
                .body("id", everyItem(notNullValue()))     //    her kaydın id'si dolu olmalı
                .time(lessThan(MAX_RESPONSE_TIME_MS), TimeUnit.MILLISECONDS); // 3) SÜRE: 3 sn altında
    }

    /**
     * TEST 2: Tek bir postu getirme
     * Path parametresi kullanımı: {id} yerine 1 yazılır -> /posts/1
     */
    @Test
    @Tag("smoke")
    @DisplayName("Tek post getirilir: alanlar beklenen değerleri taşır")
    void getSinglePost_returnsExpectedFields() {
        given()
                .spec(requestSpec)
                .pathParam("id", 1)                    // adresteki {id} = 1
        .when()
                .get("/posts/{id}")                    // GET /posts/1
        .then()
                .spec(responseSpec)
                .statusCode(200)
                .body("id", equalTo(1))                // dönen kaydın id'si 1 olmalı
                .body("userId", equalTo(1))            // 1 numaralı kullanıcıya ait olmalı
                .body("title", not(emptyOrNullString())) // başlık boş olmamalı
                .body("body", containsString("quia et suscipit")); // içerik beklenen metni içermeli
    }

    /**
     * TEST 3: JSON şema doğrulaması (sözleşme / contract testi)
     * Cevabın YAPISI kontrol edilir: zorunlu alanlar var mı, tipleri doğru mu?
     * Şema dosyası: src/test/resources/schemas/post-schema.json
     * Servis bir alanı silerse veya tipini değiştirirse bu test yakalar.
     */
    @Test
    @DisplayName("Tek post cevabı JSON şemasına uyar (sözleşme testi)")
    void getSinglePost_matchesJsonSchema() {
        given()
                .spec(requestSpec)
        .when()
                .get("/posts/1")
        .then()
                .spec(responseSpec)
                .statusCode(200)
                .body(matchesJsonSchemaInClasspath("schemas/post-schema.json")); // şemaya uygun olmalı
    }

    /**
     * TEST 4: Veri güdümlü (parametreli) test
     * Aynı test, @ValueSource'taki her değer için ayrı ayrı çalışır: id = 1, 50, 100
     * Yani bu tek metot 3 test olarak çalışır.
     */
    @ParameterizedTest(name = "post id = {0}")
    @ValueSource(ints = {1, 50, 100})          // ilk kayıt, ortadaki kayıt, son kayıt (sınır değerler)
    @DisplayName("Farklı id'ler için doğru post döner (veri güdümlü test)")
    void getPostById_returnsSameId(int postId) {
        given()
                .spec(requestSpec)
                .pathParam("id", postId)
        .when()
                .get("/posts/{id}")
        .then()
                .spec(responseSpec)
                .statusCode(200)
                .body("id", equalTo(postId));          // istenen id ile dönen id aynı olmalı
    }

    /**
     * TEST 5: Query (sorgu) parametresi ile filtreleme
     * /posts?userId=1 -> sadece 1 numaralı kullanıcının postları gelmeli
     */
    @Test
    @DisplayName("userId filtresi: sadece o kullanıcının 10 postu döner")
    void getPostsByUserId_returnsOnlyThatUsersPosts() {
        given()
                .spec(requestSpec)
                .queryParam("userId", 1)               // adrese ?userId=1 eklenir
        .when()
                .get("/posts")
        .then()
                .spec(responseSpec)
                .statusCode(200)
                .body("size()", equalTo(POSTS_PER_USER))    // 10 kayıt gelmeli
                .body("userId", everyItem(equalTo(1)));     // hepsinin userId'si 1 olmalı
    }

    /**
     * TEST 6: Cevabı Java nesnesine çevirme (deserialization)
     * Gelen JSON, Post sınıfına çevrilir ve alanlar JUnit assert'leri ile kontrol edilir.
     * Süre burada response.getTime() ile ayrıca elle kontrol edilir.
     */
    @Test
    @DisplayName("Cevap Java nesnesine çevrilir (deserialization)")
    void getSinglePost_deserializesToPojo() {
        Response response = given()
                .spec(requestSpec)
        .when()
                .get("/posts/1")
        .then()
                .spec(responseSpec)
                .statusCode(200)
                .extract().response();                 // cevabın tamamını al

        Post post = response.as(Post.class);           // JSON -> Post nesnesi

        assertEquals(1, post.getId());                 // id 1 olmalı
        assertEquals(1, post.getUserId());             // userId 1 olmalı
        assertTrue(response.getTime() < MAX_RESPONSE_TIME_MS,   // süre limit altında olmalı
                "Cevap süresi limiti aştı: " + response.getTime() + " ms");
    }

    /**
     * TEST 7: NEGATİF TEST
     * Olmayan bir kayıt istendiğinde servisin doğru davrandığını kontrol eder:
     * 404 Not Found dönmeli ve gövde boş JSON "{}" olmalı.
     * (Negatif test: sistemin hatalı/geçersiz isteğe doğru tepki verdiğini gösterir.)
     */
    @Test
    @Tag("negative")
    @DisplayName("Olmayan post istenirse 404 ve boş gövde döner (negatif test)")
    void getNonExistingPost_returns404() {
        given()
                .spec(requestSpec)
                .pathParam("id", NON_EXISTING_POST_ID) // serviste olmayan id: 99999
        .when()
                .get("/posts/{id}")
        .then()
                .statusCode(404)                       // 404 Not Found beklenir
                .body(equalTo("{}"))                   // gövde boş JSON olmalı
                .time(lessThan(MAX_RESPONSE_TIME_MS), TimeUnit.MILLISECONDS); // hata cevabı da hızlı olmalı
    }
}
