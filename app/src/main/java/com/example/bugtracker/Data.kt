package com.example.bugtracker
import android.content.Context
import androidx.room.*
import androidx.work.*
import kotlinx.coroutines.flow.Flow
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
import java.util.concurrent.TimeUnit
@Entity(tableName="issues")
data class Issue(@PrimaryKey val id:String, val title:String, val description:String, val priority:String, val status:String, val createdAt:Long, val revision:Long=1, val deleted:Boolean=false, val pending:Boolean=true)
@Dao interface IssueDao {
 @androidx.room.Query("SELECT * FROM issues WHERE deleted=0 ORDER BY createdAt DESC") fun observe():Flow<List<Issue>>
 @androidx.room.Query("SELECT * FROM issues WHERE pending=1") suspend fun pending():List<Issue>
 @androidx.room.Query("SELECT * FROM issues WHERE id=:id") suspend fun get(id:String):Issue?
 @Upsert suspend fun put(issue:Issue)
 @androidx.room.Query("UPDATE issues SET pending=0 WHERE id=:id AND revision=:revision") suspend fun acknowledge(id:String,revision:Long)
 @androidx.room.Query("DELETE FROM issues WHERE id=:id AND revision=:revision AND deleted=1") suspend fun purge(id:String,revision:Long)
}
@Database(entities=[Issue::class],version=1,exportSchema=false)
abstract class Store:RoomDatabase(){ abstract fun issues():IssueDao
 companion object { @Volatile private var instance:Store?=null
 fun get(c:Context):Store=instance ?: synchronized(this){ instance ?: Room.databaseBuilder(c.applicationContext,Store::class.java,"issues.db").build().also{instance=it} } }
}
interface Api {
 @PUT("issues/{id}") suspend fun put(@Path("id") id:String,@Body issue:Issue)
 @GET("issues") suspend fun list():List<Issue>
}
class Repository(private val c:Context){
 private val db=Store.get(c); private val dao=db.issues(); val issues=dao.observe()
 suspend fun save(issue:Issue){ db.withTransaction { val old=dao.get(issue.id); dao.put(issue.copy(revision=(old?.revision ?: 0)+1,pending=true)) }; schedule(c) }
 suspend fun delete(issue:Issue)=save(issue.copy(deleted=true))
 companion object { fun schedule(c:Context){ val work=OneTimeWorkRequestBuilder<SyncWorker>().setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).setBackoffCriteria(BackoffPolicy.EXPONENTIAL,30,TimeUnit.SECONDS).build(); WorkManager.getInstance(c).enqueueUniqueWork("sync",ExistingWorkPolicy.APPEND_OR_REPLACE,work) }
 fun periodic(c:Context){ val work=PeriodicWorkRequestBuilder<SyncWorker>(15,TimeUnit.MINUTES).setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build(); WorkManager.getInstance(c).enqueueUniquePeriodicWork("refresh",ExistingPeriodicWorkPolicy.KEEP,work) } }
}
class SyncWorker(c:Context,p:WorkerParameters):CoroutineWorker(c,p){
 override suspend fun doWork():Result {
 val db=Store.get(applicationContext); val dao=db.issues(); val api=Retrofit.Builder().client(
            okhttp3.OkHttpClient.Builder()
                .addInterceptor { chain ->
                    chain.proceed(
                        chain.request().newBuilder()
                            .header("X-API-Key", BuildConfig.API_KEY)
                            .build()
                    )
                }.build()
        ).baseUrl(BuildConfig.API_URL).addConverterFactory(GsonConverterFactory.create()).build().create(Api::class.java)
 return try { for(i in dao.pending()){ api.put(i.id,i); db.withTransaction { dao.acknowledge(i.id,i.revision) } }
 val remote=api.list(); db.withTransaction { for(i in remote){ val local=dao.get(i.id); if(local?.pending!=true && (local==null || i.revision>=local.revision)) dao.put(i.copy(pending=false)) } }; Result.success()
 } catch(e:java.io.IOException){android.util.Log.w("BugTrackerSync", "Network failure; retry scheduled", e); Result.retry()} catch(e:retrofit2.HttpException){if(e.code()>=500 || e.code()==429 || e.code()==408) Result.retry() else Result.failure()} }
}
