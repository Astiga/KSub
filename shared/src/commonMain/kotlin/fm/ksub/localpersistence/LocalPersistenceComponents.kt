package fm.ksub.localpersistence

interface LocalPersistenceComponents {
    suspend fun writeUserNameAndPassword(userName: String, password: String)
    suspend fun readUserName(): String
    suspend fun readPassword(): String
    suspend fun deleteUserNameAndPassword()
    suspend fun writeHost(host: String)
    suspend fun readHost(): String
}