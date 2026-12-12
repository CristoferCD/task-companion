package es.cristcd.taskcompanion.persistence.model

import org.jetbrains.exposed.v1.core.dao.id.IntIdTable

object RedmineUserInvalidation : IntIdTable() {
    val userToRefresh = reference("user", RedmineUser).uniqueIndex()
}