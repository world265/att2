package ru.study.dating.model;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Пользователь: личные данные, интересы, связи, фотографии и соцсети. */
public class Profile {
    private long id;
    private String name;
    private int age;
    private String city;
    private Set<String> interests = new LinkedHashSet<>();
    private List<SocialContact> contacts = new ArrayList<>();
    private Set<Long> friendIds = new LinkedHashSet<>();
    private List<Photo> photos = new ArrayList<>();

    public Profile() { }

    public Profile(long id, String name, int age, String city, Set<String> interests) {
        this.id = id;
        this.name = name;
        this.age = age;
        this.city = city;
        this.interests = new LinkedHashSet<>(interests);
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public int getAge() { return age; }
    public void setAge(int age) { this.age = age; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public Set<String> getInterests() { return interests; }
    public void setInterests(Set<String> interests) { this.interests = interests; }
    public List<SocialContact> getContacts() { return contacts; }
    public void setContacts(List<SocialContact> contacts) { this.contacts = contacts; }
    public Set<Long> getFriendIds() { return friendIds; }
    public void setFriendIds(Set<Long> friendIds) { this.friendIds = friendIds; }
    public List<Photo> getPhotos() { return photos; }
    public void setPhotos(List<Photo> photos) { this.photos = photos; }
}
