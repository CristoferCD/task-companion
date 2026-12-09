package es.cristcd.taskcompanion.redmine

import es.cristcd.taskcompanion.persistence.model.UserPreferences
import es.cristcd.taskcompanion.redmine.model.*
import es.cristcd.taskcompanion.ui.screen.issueexplore.IssueFilter
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.*
import io.ktor.client.plugins.cache.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.plugins.logging.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.util.*
import io.ktor.util.cio.*
import io.ktor.utils.io.*
import kotlinx.datetime.LocalDate
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNamingStrategy
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.io.File

object RedmineService {
    private var _client: HttpClient? = configureClientFromDB()
    private val client: HttpClient
        get() = _client ?: error("RedmineService not initialized")

    @OptIn(ExperimentalSerializationApi::class)
    private fun configureClient(url: String, key: String): HttpClient {
        return HttpClient(CIO) {
            install(Logging) {
                level = LogLevel.INFO
            }
            install(ContentNegotiation) {
                json(Json {
                    prettyPrint = true
                    ignoreUnknownKeys = true
                    explicitNulls = false
                    namingStrategy = JsonNamingStrategy.SnakeCase
                    serializersModule = SerializersModule {
                        polymorphic(CustomField::class) {
                            subclass(MultipleCustomField::class)
                            defaultDeserializer { SimpleCustomField.serializer() }
                        }
                    }
                })
            }
            install(HttpCache) {

            }
            expectSuccess = true
            defaultRequest {
                url(url)
                headers.appendIfNameAbsent("X-Redmine-API-Key", key)
            }
        }
    }

    private fun configureClientFromDB(): HttpClient? {
        val prefsDb = transaction {
            UserPreferences.selectAll().firstOrNull()
        }
        prefsDb?.let {
            val url = it[UserPreferences.redmineUrl]
            val key = it[UserPreferences.apiKey]

            if (!url.isNullOrBlank() && !key.isNullOrBlank()) {
                return configureClient(url, key)
            }
        }
        return null
    }

    suspend fun listIssuesByVersion(versionId: Long, subjectQuery: String, offset: Int, limit: Int): IssueList {
        return client.get("issues.json") {
            url {
                parameter("fixed_version_id", versionId)
                parameter("status_id", "*")
                if (subjectQuery.isNotBlank()) {
                    parameter("subject", "~$subjectQuery")
                }
                parameter("sort", "status")
                parameter("limit", limit)
                parameter("offset", offset)
            }
        }.body()
    }

    suspend fun listIssuesAssignedToMe(): IssueList {
        return client.get("issues.json") {
            url {
                parameter("limit", 50)
                parameter("assigned_to_id", "me")
                parameter("sort", "status,updated_on:desc")
            }
        }.body()
    }

    suspend fun listIssuesByQuery(queryId: Long, projectId: Long?): IssueList {
        return listIssuesByQuery(queryId, projectId, 0, 50)
    }

    suspend fun listIssuesByQuery(queryId: Long, projectId: Long?, offset: Int, limit: Int): IssueList {
        return client.get("issues.json") {
            parameter("query_id", queryId)
            if (projectId != null) {
                parameter("project_id", projectId)
            }
            parameter("limit", limit)
            parameter("offset", offset)
        }.body()
    }

    suspend fun listIssuesByFilter(filter: IssueFilter, offset: Int, limit: Int): IssueList {
        return client.get("issues.json") {
            filter.customQueryId?.let { parameter("query_id", it) }
            filter.projectId?.let { parameter("project_id", it) }
            filter.subject?.let { parameter("subject", it) }
            parameter("limit", limit)
            parameter("offset", offset)
        }.body()
    }

    suspend fun listIssuesByProject(projectId: Long, subjectQuery: String, offset: Int, limit: Int): IssueList {
        return client.get("issues.json") {
            parameter("project_id", projectId)
            parameter("status_id", "*")
            if (subjectQuery.isNotBlank()) {
                parameter("subject", "~$subjectQuery")
            }
            parameter("sort", "updated_on:desc")
            parameter("limit", limit)
            parameter("offset", offset)
        }.body()
    }

    suspend fun listMonitoredIssues(): IssueList {
        return client.get("issues.json") {
            url {
                parameter("limit", 50)
                parameter("watcher_id", "me")
                parameter("sort", "updated_on:desc")
            }
        }.body()
    }

    suspend fun getIssue(id: Long): ExtendedIssue {
        return client.get("issues/$id.json") {
            url {
                parameter("include", "relations,journals,watchers,allowed_statuses,attachments")
            }
        }.body<ExtendedIssueRoot>().issue
    }

    suspend fun getLoggedUser(): User {
        return client.get("my/account.json").body<UserRoot>().user
    }

    suspend fun watchIssue(id: Long, userId: Long) {
        client.post("issues/$id/watchers.json") {
            parameter("user_id", userId)
        }
    }

    suspend fun stopWatchingIssue(id: Long, userId: Long) {
        client.delete("issues/$id/watchers/$userId.json")
    }

    suspend fun getVersion(id: Long): Version {
        return client.get("versions/$id.json")
            .body<VersionRoot>().version
    }

    suspend fun listOpenProjectVersions(projectId: Long): List<Version> {
        return client.get("projects/$projectId/versions.json")
            .body<VersionList>().versions.filter { it.status == "open" }
            .sortedBy { it.name }
    }

    suspend fun listProjectVersions(projectId: Long): List<Version> {
        return client.get("projects/$projectId/versions.json")
            .body<VersionList>().versions
            .sortedBy { it.name }
    }

    suspend fun updateCredentials(url: String, apiKey: String): User {
        val newClient = configureClient(url, apiKey)
        val user = newClient.get("my/account.json").body<UserRoot>().user
        _client = newClient
        return user
    }

    suspend fun getProject(id: Long): Project {
        return client.get("projects/$id.json") {
            parameter("include", "trackers,issue_categories,enabled_modules,time_entry_activities,issue_custom_fields")
        }.body<ProjectRoot>().project
    }

    suspend fun listProjects(): List<Project> {
        return client.get("projects.json").body<ProjectList>().projects
    }

    suspend fun updateIssueAttribute(issueId: Long, form: IssueForm) {
        client.put("issues/$issueId.json") {
            contentType(ContentType.Application.Json)
            setBody(IssueFormRoot(form))
        }
    }

    suspend fun listStatus(): List<IssueStatus> {
        return client.get("issue_statuses.json").body<IssueStatusList>().issueStatuses
    }

    suspend fun listAllQueries(): List<Query> {
        val result = mutableListOf<Query>()
        val limit = 100
        var offset = 0
        do {
            val items = client.get("queries.json") {
                parameter("limit", limit)
                parameter("offset", offset)
            }.body<QueriesRoot>()

            result.addAll(items.queries)
            offset += items.queries.size

        } while (items.queries.isNotEmpty())

        return result
    }

    suspend fun downloadFile(downloadUrl: String, output: File) {
        client.prepareGet(downloadUrl).execute { httpResponse ->
            val channel: ByteReadChannel = httpResponse.body()
            channel.copyAndClose(output.writeChannel())
        }
    }

    suspend fun search(query: String): List<SearchResult> {
        return client.get("search.json") {
            parameter("q", query)
            parameter("scope", "my_project")
            parameter("titles_only", 1)
            parameter("issues", 1)
            parameter("limit", 100)
        }.body<SearchRoot>().results
    }

    suspend fun listPriorities(): List<IssuePriority> {
        return client.get("enumerations/issue_priorities.json").body<IssuePrioritiesList>().issuePriorities
    }

    suspend fun listTimeEntryActivities(): List<TimeEntryActivity> {
        return client.get("enumerations/time_entry_activities.json").body<TimeEntryActivitiesList>().timeEntryActivities
    }

    suspend fun listUserMemberships(projectId: Long, offset: Int, limit: Int): MembershipList {
        return client.get("projects/$projectId/memberships.json") {
            parameter("limit", limit)
            parameter("offset", offset)
        }.body()
    }

    suspend fun getUser(userId: Long): User? {
        val response = client.get("users/$userId.json")
        if (response.status == HttpStatusCode.NotFound) {
            return null
        }
        return response.body<UserRoot>().user
    }

    suspend fun listTimeEntries(day: LocalDate): List<TimeEntry> {
        return client.get("time_entries.json") {
            parameter("user_id", "me")
            parameter("from", day)
            parameter("to", day)
            parameter("limit", 100)
        }.body<TimeEntriesList>().timeEntries
    }

    fun clearCredentials() {
        _client = null
    }

    suspend fun updateTimeEntries(timeEntryFormList: List<TimeEntryForm>) {
        timeEntryFormList.forEach { timeEntryForm ->
            client.post("time_entries.json") {
                contentType(ContentType.Application.Json)
                setBody(TimeEntryFormRoot(timeEntryForm))
            }
        }
    }
}