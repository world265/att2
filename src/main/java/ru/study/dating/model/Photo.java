package ru.study.dating.model;

import java.util.LinkedHashSet;
import java.util.Set;

/** Фотография профиля со списком пользователей, поставивших лайк. */
public class Photo {
    private long id;
    private String url;
    private Set<Long> likedBy = new LinkedHashSet<>();

    public Photo() { }

    public Photo(long id, String url) {
        this.id = id;
        this.url = url;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
    public Set<Long> getLikedBy() { return likedBy; }
    public void setLikedBy(Set<Long> likedBy) { this.likedBy = likedBy; }
}
