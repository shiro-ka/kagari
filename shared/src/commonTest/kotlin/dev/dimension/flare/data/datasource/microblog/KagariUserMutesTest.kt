package dev.dimension.flare.data.datasource.microblog

import androidx.room3.Room
import dev.dimension.flare.RobolectricTest
import dev.dimension.flare.data.database.cache.CacheDatabase
import dev.dimension.flare.data.database.cache.model.DbUserRelation
import dev.dimension.flare.data.database.createDatabaseDriver
import dev.dimension.flare.memoryDatabaseBuilder
import dev.dimension.flare.model.AccountType
import dev.dimension.flare.model.MicroBlogKey
import dev.dimension.flare.ui.model.UiRelation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class KagariUserMutesTest : RobolectricTest() {
    private lateinit var db: CacheDatabase

    private val mastodon = AccountType.Specific(MicroBlogKey("viewer", "mastodon.example"))
    private val misskey = AccountType.Specific(MicroBlogKey("viewer", "misskey.example"))
    private val muted = MicroBlogKey("muted", "mastodon.example")
    private val unmuted = MicroBlogKey("unmuted", "mastodon.example")

    @BeforeTest
    fun setup() {
        db =
            Room
                .memoryDatabaseBuilder<CacheDatabase>()
                .setDriver(createDatabaseDriver())
                .setQueryCoroutineContext(Dispatchers.Unconfined)
                .build()
    }

    @AfterTest
    fun tearDown() {
        db.close()
    }

    @Test
    fun mutesComeFromTheSavedRelations() =
        runTest {
            db.userDao().insertUserRelation(DbUserRelation(mastodon, muted, UiRelation(muted = true)))
            db.userDao().insertUserRelation(DbUserRelation(mastodon, unmuted, UiRelation(muted = false)))
            db.userDao().insertUserRelation(DbUserRelation(misskey, muted, UiRelation(muted = false)))

            assertEquals(
                mapOf<Pair<AccountType, MicroBlogKey>, Boolean>(
                    (mastodon to muted) to true,
                    (mastodon to unmuted) to false,
                    (misskey to muted) to false,
                ),
                db.kagariUserMutes().first(),
            )
        }

    @Test
    fun aNewFlowReadsTheMutesSavedBefore() =
        runTest {
            db.userDao().insertUserRelation(DbUserRelation(mastodon, muted, UiRelation(muted = true)))
            db.kagariUserMutes().first()

            assertEquals(true, db.kagariUserMutes().first()[mastodon to muted])
        }

    @Test
    fun unmutingUpdatesTheMap() =
        runTest {
            db.userDao().insertUserRelation(DbUserRelation(mastodon, muted, UiRelation(muted = true)))
            db.userDao().insertUserRelation(DbUserRelation(mastodon, muted, UiRelation(muted = false)))

            assertEquals(false, db.kagariUserMutes().first()[mastodon to muted])
        }
}
