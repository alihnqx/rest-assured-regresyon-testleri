package com.alihan.api;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static io.restassured.RestAssured.given;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * POST İSTEKLERİ İÇİN REGRESYON TESTLERİ (request body içerir)
 *
 * POST = servise yeni veri GÖNDERME / kayıt OLUŞTURMA isteği.
 * Gönderilen veri isteğin gövdesinde (request body) JSON olarak gider.
 *
 * Not: JSONPlaceholder sahte (fake) bir servistir. Kaydı gerçekten saklamaz,
 * ama gönderilen gövdeyi id: 101 ekleyerek geri döndürür. Bu, doğrulama için yeterlidir.
 */
@DisplayName("POST /posts regresyon testleri")
class PostsCreateTest extends BaseTest {

    /**
     * TEST 1: Java nesnesi (POJO) ile yeni post oluşturma
     * Ödevdeki "request body içeren POST" maddesi + üç kontrol (status, body, süre).
     */
    @Test
    @Tag("smoke")
    @DisplayName("Yeni post oluşturulur: 201, gövde geri döner, süre limiti")
    void createPost_withPojoBody_returns201() {
        // Gönderilecek veriyi hazırla (Jackson bunu otomatik olarak JSON'a çevirecek)
        Post newPost = new Post(1,
                "Rest Assured ile API testi",
                "Kapadokya Universitesi - Yazilim Test Muhendisligi proje odevi");

        given()
                .spec(requestSpec)
                .body(newPost)                         // REQUEST BODY: nesne JSON olarak gönderilir
        .when()
                .post("/posts")                        // POST https://jsonplaceholder.typicode.com/posts
        .then()
                .spec(responseSpec)                    // ortak kontroller: JSON + süre limiti
                .statusCode(201)                       // 1) STATUS: 201 Created (yeni kayıt oluştu)
                .body("id", equalTo(EXPECTED_NEW_POST_ID))     // 2) BODY: yeni kayda 101 id'si verilmeli
                .body("userId", equalTo(newPost.getUserId()))  //    gönderdiğimiz alanlar aynen dönmeli
                .body("title", equalTo(newPost.getTitle()))
                .body("body", equalTo(newPost.getBody()))
                .time(lessThan(MAX_RESPONSE_TIME_MS), TimeUnit.MILLISECONDS); // 3) SÜRE: 3 sn altında
    }

    /**
     * TEST 2: Cevabın şemaya uygunluğu + cevabı nesneye çevirip karşılaştırma
     * Gönderilen (sent) ve geri dönen (received) nesneler alan alan karşılaştırılır.
     */
    @Test
    @DisplayName("Oluşturulan post cevabı şemaya uyar ve nesneye çevrilir")
    void createPost_responseMatchesSchemaAndPojo() {
        Post sent = new Post(7, "Sema testi", "Cevap yapisi bozulmamali");

        Post received = given()
                .spec(requestSpec)
                .body(sent)
        .when()
                .post("/posts")
        .then()
                .spec(responseSpec)
                .statusCode(201)
                .body(matchesJsonSchemaInClasspath("schemas/post-schema.json")) // yapı doğru mu?
                .extract().as(Post.class);             // cevabı Post nesnesine çevir

        assertEquals(EXPECTED_NEW_POST_ID, received.getId());   // id 101 olmalı
        assertEquals(sent.getTitle(), received.getTitle());     // başlık aynı olmalı
        assertEquals(sent.getUserId(), received.getUserId());   // userId aynı olmalı
    }

    /**
     * TEST 3: Map ile gövde gönderme
     * POJO sınıfı yazmadan, anahtar-değer (Map) yapısıyla da JSON gövde oluşturulabilir.
     */
    @Test
    @DisplayName("Map ile gönderilen gövde de doğru işlenir")
    void createPost_withMapBody_returns201() {
        Map<String, Object> body = new HashMap<>();
        body.put("userId", 3);                         // -> "userId": 3
        body.put("title", "Map ile olusturuldu");      // -> "title": "..."
        body.put("body", "Turkce karakter testi: cagri, sule, ozge, igdir");

        given()
                .spec(requestSpec)
                .body(body)                            // Map otomatik olarak JSON'a çevrilir
        .when()
                .post("/posts")
        .then()
                .spec(responseSpec)
                .statusCode(201)
                .body("id", notNullValue())            // yeni kayda id verilmiş olmalı
                .body("title", equalTo("Map ile olusturuldu"))
                .body("body", containsString("Turkce karakter"));
    }

    /**
     * TEST 4: Veri güdümlü (parametreli) POST testi
     * @CsvSource'taki her satır ayrı bir test olarak çalışır (3 satır = 3 test).
     * Her satırda: userId, title
     */
    @ParameterizedTest(name = "userId={0}, title={1}")
    @CsvSource({
            "1, Birinci baslik",
            "5, Ikinci baslik",
            "10, Ucuncu baslik"
    })
    @DisplayName("Farklı verilerle post oluşturma (veri güdümlü test)")
    void createPost_withDifferentData(int userId, String title) {
        given()
                .spec(requestSpec)
                .body(new Post(userId, title, "Veri gudumlu test govdesi"))
        .when()
                .post("/posts")
        .then()
                .spec(responseSpec)
                .statusCode(201)
                .body("userId", equalTo(userId))       // gönderilen userId aynen dönmeli
                .body("title", equalTo(title));        // gönderilen başlık aynen dönmeli
    }
}
