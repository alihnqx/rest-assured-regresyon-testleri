package com.alihan.api;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * POST MODELİ (POJO: Plain Old Java Object – sade Java nesnesi)
 *
 * Servisteki bir "post" kaydı şu JSON yapısındadır:
 * {
 *   "userId": 1,
 *   "id": 1,
 *   "title": "...",
 *   "body": "..."
 * }
 *
 * Bu sınıf o yapının Java karşılığıdır. İki yönde kullanılır:
 *  - POST isteğinde: Java nesnesi otomatik olarak JSON'a çevrilir (serialization).
 *  - GET cevabında: gelen JSON tekrar bu nesneye çevrilir (deserialization).
 * Çeviriyi Jackson kütüphanesi yapar (pom.xml'de jackson-databind).
 */
@JsonIgnoreProperties(ignoreUnknown = true) // JSON'da bilmediğimiz bir alan gelirse hata verme, yok say
public class Post {

    private Integer id;       // kaydın numarası (servis verir)
    private Integer userId;   // kaydı oluşturan kullanıcının numarası
    private String title;     // başlık
    private String body;      // içerik

    /** Boş yapıcı: Jackson'ın JSON'dan nesne oluşturabilmesi için gerekli. */
    public Post() {
    }

    /** Yeni kayıt oluştururken kullanılır (id'yi servis kendisi verir). */
    public Post(Integer userId, String title, String body) {
        this.userId = userId;
        this.title = title;
        this.body = body;
    }

    // ---- Getter / Setter metotları: Jackson alanları bunlar üzerinden okur ve yazar ----

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public Integer getUserId() { return userId; }
    public void setUserId(Integer userId) { this.userId = userId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }

    /** Konsolda okunabilir görünmesi için (log ve hata mesajlarında işe yarar). */
    @Override
    public String toString() {
        return "Post{id=" + id + ", userId=" + userId + ", title='" + title + "'}";
    }
}
