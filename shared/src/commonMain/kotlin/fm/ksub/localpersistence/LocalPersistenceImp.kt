package fm.ksub.localpersistence

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import fm.ksub.network.ApiConstants

class LocalPersistenceImp(private val dataStore: DataStore<Preferences>) : LocalPersistenceComponents {
    override suspend fun writeUserNameAndPassword(userName: String, password: String) {
        dataStore.edit {
            it[ApiConstants.Datastore.USERNAME_TOKEN] = userName
            it[ApiConstants.Datastore.PASSWORD_TOKEN] = password
        }
    }

    override suspend fun readUserName(): String {
      return dataStore.data.map { preferences ->
            preferences[ApiConstants.Datastore.USERNAME_TOKEN] ?: ""
        }.first()
    }

    override suspend fun readPassword(): String {
        return dataStore.data.map { preferences ->
            preferences[ApiConstants.Datastore.PASSWORD_TOKEN] ?: ""
        }.first()
    }

    override suspend fun deleteUserNameAndPassword() {
        dataStore.edit {
            it.remove(ApiConstants.Datastore.USERNAME_TOKEN)
            it.remove(ApiConstants.Datastore.PASSWORD_TOKEN)
        }
    }

    override suspend fun writeHost(host: String) {
        dataStore.edit {
            it[ApiConstants.Datastore.HOST_TOKEN] = host
        }
    }

    override suspend fun readHost(): String {
        return dataStore.data.map { preferences ->
            preferences[ApiConstants.Datastore.HOST_TOKEN] ?: ""
        }.first()
    }
}