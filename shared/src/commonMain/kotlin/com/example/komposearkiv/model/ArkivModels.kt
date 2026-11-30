package com.example.komposearkiv.model

import androidx.compose.ui.graphics.Color

enum class NavRailDestination {
    Mail,
    Calendar,
    Contacts,
    ToDo,
    OrgChart,
    Feed,
    Viva,
    OneDrive,
    MoreApps,
}

enum class RibbonTab(val label: String) {
    Start("Start"),
    Design("Design"),
    Layout("Layout"),
    View("View"),
}

enum class MailListTab(val label: String) {
    Focused("Focused"),
    Other("Other"),
}

enum class FolderKind {
    Inbox,
    Folder,
    Drafts,
    Sent,
    Deleted,
    Junk,
    Archive,
}

data class FolderItem(
    val id: String,
    val name: String,
    val kind: FolderKind,
    val unreadCount: Int? = null,
)

data class FolderGroup(
    val id: String,
    val title: String,
    val initiallyExpanded: Boolean,
    val folders: List<FolderItem>,
)

data class AvatarAppearance(
    val backgroundColor: Color,
    val skinColor: Color,
    val hairColor: Color,
    val shirtColor: Color,
    val longHair: Boolean = false,
    val hasGlasses: Boolean = false,
    val hasBeard: Boolean = false,
)

data class EmailMessage(
    val id: String,
    val group: String,
    val sender: String,
    val subject: String,
    val preview: String,
    val timestamp: String,
    val isUnread: Boolean,
    val isPinned: Boolean = false,
    val hasThreadChevron: Boolean = false,
    val isFocused: Boolean = true,
    val avatar: AvatarAppearance,
)

object ArkivSampleData {
    val folderGroups: List<FolderGroup> = listOf(
        FolderGroup(
            id = "favorites",
            title = "Favorites",
            initiallyExpanded = true,
            folders = listOf(
                FolderItem("fav_inbox", "Inbox", FolderKind.Inbox, unreadCount = 8),
                FolderItem("fav_expenses", "Expenses", FolderKind.Folder),
                FolderItem("fav_invoices", "Invoices", FolderKind.Folder, unreadCount = 2),
            ),
        ),
        FolderGroup(
            id = "katyreid",
            title = "katyreid@outlook.com",
            initiallyExpanded = true,
            folders = listOf(
                FolderItem("main_inbox", "Inbox", FolderKind.Inbox, unreadCount = 8),
                FolderItem("main_drafts", "Drafts", FolderKind.Drafts),
                FolderItem("main_sent", "Sent Items", FolderKind.Sent),
                FolderItem("main_deleted", "Deleted Items", FolderKind.Deleted),
                FolderItem("main_junk", "Junk Email", FolderKind.Junk),
                FolderItem("main_archive", "Archive", FolderKind.Archive),
            ),
        ),
        FolderGroup(
            id = "gmail",
            title = "katri0487@gmail.com",
            initiallyExpanded = false,
            folders = listOf(
                FolderItem("gmail_inbox", "Inbox", FolderKind.Inbox, unreadCount = 3),
                FolderItem("gmail_sent", "Sent", FolderKind.Sent),
            ),
        ),
        FolderGroup(
            id = "yahoo",
            title = "katri0487@yahoo.com",
            initiallyExpanded = false,
            folders = listOf(
                FolderItem("yahoo_inbox", "Inbox", FolderKind.Inbox),
                FolderItem("yahoo_archive", "Archive", FolderKind.Archive),
            ),
        ),
    )

    val messages: List<EmailMessage> = listOf(
        EmailMessage(
            id = "amanda",
            group = "Pinned",
            sender = "Amanda Brady",
            subject = "Team pictures",
            preview = "We look forward to meeting our fall int...",
            timestamp = "8:46 AM",
            isUnread = true,
            isPinned = true,
            hasThreadChevron = true,
            avatar = AvatarAppearance(
                backgroundColor = Color(0xFFDDE8F0),
                skinColor = Color(0xFFECC6AD),
                hairColor = Color(0xFF9C6644),
                shirtColor = Color(0xFF3E6B89),
                longHair = true,
            ),
        ),
        EmailMessage(
            id = "laurence",
            group = "Today",
            sender = "Laurence Gilbertson",
            subject = "September Expense Reports",
            preview = "Hello, Please see the updated instructio...",
            timestamp = "11:12 AM",
            isUnread = true,
            hasThreadChevron = true,
            avatar = AvatarAppearance(
                backgroundColor = Color(0xFFDCE3E9),
                skinColor = Color(0xFFE7C2AC),
                hairColor = Color(0xFF6B6560),
                shirtColor = Color(0xFF475569),
                hasGlasses = true,
            ),
        ),
        EmailMessage(
            id = "mona",
            group = "Today",
            sender = "Mona Kane",
            subject = "Event Announcement Content...",
            preview = "Hi team, I hope you're all doing well. Let's...",
            timestamp = "11:11 AM",
            isUnread = true,
            hasThreadChevron = false,
            avatar = AvatarAppearance(
                backgroundColor = Color(0xFFD5E3EC),
                skinColor = Color(0xFFDCB397),
                hairColor = Color(0xFF231F20),
                shirtColor = Color(0xFF334155),
                longHair = true,
            ),
        ),
        EmailMessage(
            id = "cameron",
            group = "Today",
            sender = "Cameron Evans",
            subject = "Diversity & Inclusion Planning",
            preview = "Let's get together and discuss the D&I...",
            timestamp = "10:38 AM",
            isUnread = false,
            hasThreadChevron = true,
            avatar = AvatarAppearance(
                backgroundColor = Color(0xFFE7DFD5),
                skinColor = Color(0xFFD5A682),
                hairColor = Color(0xFF2B221E),
                shirtColor = Color(0xFF6D4C41),
                hasBeard = true,
            ),
        ),
        EmailMessage(
            id = "elvia",
            group = "Yesterday",
            sender = "Elvia Atkins",
            subject = "Project Tracker Design Doc",
            preview = "Here is comprehensive and user-friendl...",
            timestamp = "3:55 PM",
            isUnread = false,
            hasThreadChevron = false,
            avatar = AvatarAppearance(
                backgroundColor = Color(0xFFE4E8EC),
                skinColor = Color(0xFFEBCCB9),
                hairColor = Color(0xFF1F1D1C),
                shirtColor = Color(0xFF2C3E50),
                longHair = true,
            ),
        ),
        EmailMessage(
            id = "kadji",
            group = "Yesterday",
            sender = "Kadji Bell",
            subject = "Research Project Update",
            preview = "I hope this email finds you all well. I want...",
            timestamp = "2:21 PM",
            isUnread = false,
            hasThreadChevron = true,
            avatar = AvatarAppearance(
                backgroundColor = Color(0xFFE2DDD6),
                skinColor = Color(0xFF8D5B42),
                hairColor = Color(0xFF1A1614),
                shirtColor = Color(0xFFB48A3E),
                hasBeard = true,
            ),
        ),
        EmailMessage(
            id = "other_newsletter",
            group = "Today",
            sender = "Contoso Events",
            subject = "Autumn Town Hall Registration",
            preview = "Reserve your seat for next Tuesday's live...",
            timestamp = "9:15 AM",
            isUnread = false,
            isFocused = false,
            avatar = AvatarAppearance(
                backgroundColor = Color(0xFFE1ECF4),
                skinColor = Color(0xFFE2BA9E),
                hairColor = Color(0xFF4A3728),
                shirtColor = Color(0xFF0F6CBD),
            ),
        ),
    )
}
