package com.example.domain.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.CatFacebookPosts
import com.example.ui.theme.CatFacebookReels
import com.example.ui.theme.CatFacebookStories
import com.example.ui.theme.CatFacebookVideos
import com.example.ui.theme.CatInstagramPosts
import com.example.ui.theme.CatInstagramReels
import com.example.ui.theme.CatInstagramStories
import com.example.ui.theme.CatOtherApps
import com.example.ui.theme.CatRedditPosts
import com.example.ui.theme.CatSnapchatSpotlight
import com.example.ui.theme.CatSnapchatStories
import com.example.ui.theme.CatThreadsPosts
import com.example.ui.theme.CatXPosts
import com.example.ui.theme.CatYouTubeShorts
import com.example.ui.theme.CatYouTubeVideos

enum class ContentKind {
    REELS,
    POSTS,
    STORIES,
    VIDEOS
}

enum class ContentCategory(
    val displayName: String,
    val platformName: String,
    val packageNames: Set<String>,
    val color: Color,
    val colorLabel: String,
    val defaultDailyLimit: Int,
    val unitLabel: String,
    val contentKind: ContentKind
) {
    INSTAGRAM_REELS(
        displayName = "Instagram Reels",
        platformName = "Instagram",
        packageNames = setOf("com.instagram.android"),
        color = CatInstagramReels,
        colorLabel = "Red",
        defaultDailyLimit = 20,
        unitLabel = "reels",
        contentKind = ContentKind.REELS
    ),
    INSTAGRAM_STORIES(
        displayName = "Instagram Stories",
        platformName = "Instagram",
        packageNames = setOf("com.instagram.android"),
        color = CatInstagramStories,
        colorLabel = "Pink",
        defaultDailyLimit = 25,
        unitLabel = "stories",
        contentKind = ContentKind.STORIES
    ),
    INSTAGRAM_POSTS(
        displayName = "Instagram Posts",
        platformName = "Instagram",
        packageNames = setOf("com.instagram.android"),
        color = CatInstagramPosts,
        colorLabel = "Purple",
        defaultDailyLimit = 35,
        unitLabel = "posts",
        contentKind = ContentKind.POSTS
    ),
    YOUTUBE_SHORTS(
        displayName = "YouTube Shorts",
        platformName = "YouTube",
        packageNames = setOf("com.google.android.youtube"),
        color = CatYouTubeShorts,
        colorLabel = "Green",
        defaultDailyLimit = 15,
        unitLabel = "shorts",
        contentKind = ContentKind.REELS
    ),
    YOUTUBE_VIDEOS(
        displayName = "YouTube Videos",
        platformName = "YouTube",
        packageNames = setOf("com.google.android.youtube"),
        color = CatYouTubeVideos,
        colorLabel = "Blue",
        defaultDailyLimit = 10,
        unitLabel = "videos",
        contentKind = ContentKind.VIDEOS
    ),
    FACEBOOK_REELS(
        displayName = "Facebook Reels",
        platformName = "Facebook",
        packageNames = setOf("com.facebook.katana", "com.facebook.lite"),
        color = CatFacebookReels,
        colorLabel = "Cyan",
        defaultDailyLimit = 10,
        unitLabel = "reels",
        contentKind = ContentKind.REELS
    ),
    FACEBOOK_STORIES(
        displayName = "Facebook Stories",
        platformName = "Facebook",
        packageNames = setOf("com.facebook.katana", "com.facebook.lite"),
        color = CatFacebookStories,
        colorLabel = "Teal",
        defaultDailyLimit = 20,
        unitLabel = "stories",
        contentKind = ContentKind.STORIES
    ),
    FACEBOOK_POSTS(
        displayName = "Facebook Posts",
        platformName = "Facebook",
        packageNames = setOf("com.facebook.katana", "com.facebook.lite"),
        color = CatFacebookPosts,
        colorLabel = "Orange",
        defaultDailyLimit = 30,
        unitLabel = "posts",
        contentKind = ContentKind.POSTS
    ),
    FACEBOOK_VIDEOS(
        displayName = "Facebook Videos",
        platformName = "Facebook",
        packageNames = setOf("com.facebook.katana", "com.facebook.lite"),
        color = CatFacebookVideos,
        colorLabel = "Indigo",
        defaultDailyLimit = 10,
        unitLabel = "videos",
        contentKind = ContentKind.VIDEOS
    ),
    THREADS_POSTS(
        displayName = "Threads Posts",
        platformName = "Threads",
        packageNames = setOf("com.instagram.barcelona"),
        color = CatThreadsPosts,
        colorLabel = "Violet",
        defaultDailyLimit = 30,
        unitLabel = "posts",
        contentKind = ContentKind.POSTS
    ),
    X_POSTS(
        displayName = "X Posts",
        platformName = "X / Twitter",
        packageNames = setOf("com.twitter.android"),
        color = CatXPosts,
        colorLabel = "Sky Blue",
        defaultDailyLimit = 25,
        unitLabel = "posts",
        contentKind = ContentKind.POSTS
    ),
    REDDIT_POSTS(
        displayName = "Reddit Posts",
        platformName = "Reddit",
        packageNames = setOf("com.reddit.frontpage"),
        color = CatRedditPosts,
        colorLabel = "Orange",
        defaultDailyLimit = 20,
        unitLabel = "posts",
        contentKind = ContentKind.POSTS
    ),
    SNAPCHAT_STORIES(
        displayName = "Snapchat Stories",
        platformName = "Snapchat",
        packageNames = setOf("com.snapchat.android"),
        color = CatSnapchatStories,
        colorLabel = "Yellow",
        defaultDailyLimit = 15,
        unitLabel = "stories",
        contentKind = ContentKind.STORIES
    ),
    SNAPCHAT_SPOTLIGHT(
        displayName = "Snapchat Spotlight",
        platformName = "Snapchat",
        packageNames = setOf("com.snapchat.android"),
        color = CatSnapchatSpotlight,
        colorLabel = "Gold",
        defaultDailyLimit = 15,
        unitLabel = "spotlights",
        contentKind = ContentKind.REELS
    ),
    OTHER_APPS(
        displayName = "Other Feeds",
        platformName = "Other Apps",
        packageNames = emptySet(),
        color = CatOtherApps,
        colorLabel = "Slate",
        defaultDailyLimit = 50,
        unitLabel = "items",
        contentKind = ContentKind.POSTS
    );

    companion object {
        val socialCategories: List<ContentCategory>
            get() = entries.filter { it != OTHER_APPS }

        val knownSocialPackages: Set<String>
            get() = entries.flatMap { it.packageNames }.toSet()

        fun fromName(name: String): ContentCategory? =
            entries.firstOrNull { it.name == name }
    }
}
