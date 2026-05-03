package com.example.caryuk;

public class OnboardingItem {
    private String chapter;
    private String title;
    private String subtitle;

    public OnboardingItem(String chapter, String title, String subtitle) {
        this.chapter = chapter;
        this.title = title;
        this.subtitle = subtitle;
    }

    public String getChapter() { return chapter; }
    public String getTitle() { return title; }
    public String getSubtitle() { return subtitle; }
}