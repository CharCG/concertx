package com.example.concertx.data.db

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.core.content.contentValuesOf
import androidx.core.database.sqlite.transaction
import com.example.concertx.data.model.Concert
import com.example.concertx.data.model.Transaction
import com.example.concertx.data.model.User

class DatabaseHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {
    companion object {
        private const val DATABASE_NAME = "concertx.db"
        private const val DATABASE_VERSION = 1

        private const val TABLE_USERS = "Users"
        private const val TABLE_CONCERTS = "Concerts"
        private const val TABLE_TRANSACTIONS = "Transactions"
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE $TABLE_USERS (
                UserID INTEGER PRIMARY KEY AUTOINCREMENT,
                Email TEXT NOT NULL,
                Username TEXT NOT NULL UNIQUE,
                PhoneNumber TEXT NOT NULL,
                Password TEXT NOT NULL
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE $TABLE_CONCERTS (
                ConcertID INTEGER PRIMARY KEY,
                Title TEXT NOT NULL,
                Artist TEXT NOT NULL,
                Venue TEXT NOT NULL,
                City TEXT NOT NULL,
                Latitude REAL NOT NULL,
                Longitude REAL NOT NULL,
                Date TEXT NOT NULL,
                Price INTEGER NOT NULL,
                Image TEXT NOT NULL,
                Description TEXT NOT NULL,
                Stock INTEGER NOT NULL
            )
        """.trimIndent())

        db.execSQL("""
            CREATE TABLE $TABLE_TRANSACTIONS (
                TransactionID INTEGER PRIMARY KEY AUTOINCREMENT,
                UserId INTEGER NOT NULL,
                ConcertId INTEGER NOT NULL,
                Quantity INTEGER NOT NULL,
                FOREIGN KEY(UserId) REFERENCES $TABLE_USERS(UserID) ON DELETE CASCADE,
                FOREIGN KEY(ConcertId) REFERENCES $TABLE_CONCERTS(ConcertID) ON DELETE CASCADE
            )
        """.trimIndent())
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_TRANSACTIONS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_CONCERTS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_USERS")
        onCreate(db)
    }

    fun isUsernameTaken(username: String): Boolean {
        readableDatabase.rawQuery(
            "SELECT 1 FROM $TABLE_USERS WHERE Username = ? LIMIT 1",
            arrayOf(username)
        ).use { cursor ->
            return cursor.moveToFirst()
        }
    }

    fun registerUser(user: User): Long {
        val values = contentValuesOf(
            "Email" to user.email,
            "Username" to user.username,
            "PhoneNumber" to user.phoneNumber,
            "Password" to user.password
        )
        return writableDatabase.insert(TABLE_USERS, null, values)
    }

    fun authenticateUser(username: String, password: String): User? {
        readableDatabase.rawQuery(
            "SELECT * FROM $TABLE_USERS WHERE Username = ? AND Password = ? LIMIT 1",
            arrayOf(username, password)
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.toUser() else null
        }
    }

    fun getUserById(userId: Int): User? {
        readableDatabase.rawQuery(
            "SELECT * FROM $TABLE_USERS WHERE UserID = ? LIMIT 1",
            arrayOf(userId.toString())
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.toUser() else null
        }
    }

    fun insertConcertsIfNotExists(concerts: List<Concert>) {
        writableDatabase.transaction {
            for (concert in concerts) {
                val values = contentValuesOf(
                    "ConcertID" to concert.concertId,
                    "Title" to concert.title,
                    "Artist" to concert.artist,
                    "Venue" to concert.venue,
                    "City" to concert.city,
                    "Latitude" to concert.latitude,
                    "Longitude" to concert.longitude,
                    "Date" to concert.date,
                    "Price" to concert.price,
                    "Image" to concert.image,
                    "Description" to concert.description,
                    "Stock" to concert.stock
                )
                insertWithOnConflict(TABLE_CONCERTS, null, values, SQLiteDatabase.CONFLICT_IGNORE)
            }
        }
    }

    fun getAllConcerts(): List<Concert> {
        val list = mutableListOf<Concert>()
        readableDatabase.rawQuery("SELECT * FROM $TABLE_CONCERTS", null).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(cursor.toConcert())
            }
        }
        return list
    }

    fun getConcertById(concertId: Int): Concert? {
        readableDatabase.rawQuery(
            "SELECT * FROM $TABLE_CONCERTS WHERE ConcertID = ? LIMIT 1",
            arrayOf(concertId.toString())
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.toConcert() else null
        }
    }

    fun searchConcerts(keyword: String): List<Concert> {
        val list = mutableListOf<Concert>()
        val escaped = keyword.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
        val pattern = "%$escaped%"
        readableDatabase.rawQuery(
            """
            SELECT * FROM $TABLE_CONCERTS
            WHERE Title LIKE ? ESCAPE '\' COLLATE NOCASE
               OR Artist LIKE ? ESCAPE '\' COLLATE NOCASE
               OR City LIKE ? ESCAPE '\' COLLATE NOCASE
            """.trimIndent(),
            arrayOf(pattern, pattern, pattern)
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(cursor.toConcert())
            }
        }
        return list
    }

    fun buyTicket(userId: Int, concertId: Int, quantity: Int): Boolean {
        return writableDatabase.transaction {
            val currentStock = rawQuery(
                "SELECT Stock FROM $TABLE_CONCERTS WHERE ConcertID = ?",
                arrayOf(concertId.toString())
            ).use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0) else -1
            }

            if (quantity !in 1..currentStock) return false

            val txValues = contentValuesOf(
                "UserId" to userId,
                "ConcertId" to concertId,
                "Quantity" to quantity
            )
            val insertedId = insert(TABLE_TRANSACTIONS, null, txValues)
            if (insertedId == -1L) return false

            val stockValues = contentValuesOf("Stock" to currentStock - quantity)
            val updatedRows = update(
                TABLE_CONCERTS,
                stockValues,
                "ConcertID = ?",
                arrayOf(concertId.toString())
            )
            if (updatedRows <= 0) return false

            true
        }
    }

    fun getUserTransactions(userId: Int): List<Transaction> {
        val list = mutableListOf<Transaction>()
        readableDatabase.rawQuery(
            """
            SELECT t.TransactionID, t.UserId, t.ConcertId, t.Quantity,
                   c.Title, c.Venue, c.Date, c.Image
            FROM $TABLE_TRANSACTIONS t
            INNER JOIN $TABLE_CONCERTS c ON t.ConcertId = c.ConcertID
            WHERE t.UserId = ?
            ORDER BY t.TransactionID DESC
            """.trimIndent(),
            arrayOf(userId.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(cursor.toTransaction())
            }
        }
        return list
    }

    fun updateTransactionQuantity(transactionId: Int, newQuantity: Int): String? {
        return writableDatabase.transaction {
            val row = rawQuery(
                """
                SELECT t.ConcertId, t.Quantity, c.Stock
                FROM $TABLE_TRANSACTIONS t
                INNER JOIN $TABLE_CONCERTS c ON t.ConcertId = c.ConcertID
                WHERE t.TransactionID = ?
                """.trimIndent(),
                arrayOf(transactionId.toString())
            ).use { cursor ->
                if (cursor.moveToFirst()) Triple(cursor.getInt(0), cursor.getInt(1), cursor.getInt(2)) else null
            } ?: return "Transaction not found"

            val (concertId, oldQty, stock) = row
            val delta = newQuantity - oldQty
            if (delta > stock) return "Exceeds available stock (${stock + oldQty})"

            update(
                TABLE_TRANSACTIONS,
                contentValuesOf("Quantity" to newQuantity),
                "TransactionID = ?",
                arrayOf(transactionId.toString())
            )
            update(
                TABLE_CONCERTS,
                contentValuesOf("Stock" to stock - delta),
                "ConcertID = ?",
                arrayOf(concertId.toString())
            )
            null
        }
    }

    fun deleteTransaction(transactionId: Int): Boolean {
        return writableDatabase.transaction {
            val row = rawQuery(
                "SELECT ConcertId, Quantity FROM $TABLE_TRANSACTIONS WHERE TransactionID = ?",
                arrayOf(transactionId.toString())
            ).use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0) to cursor.getInt(1) else null
            } ?: return false

            val (concertId, qty) = row
            val deleted = delete(TABLE_TRANSACTIONS, "TransactionID = ?", arrayOf(transactionId.toString())) > 0
            if (!deleted) return false

            execSQL(
                "UPDATE $TABLE_CONCERTS SET Stock = Stock + ? WHERE ConcertID = ?",
                arrayOf(qty, concertId)
            )
            true
        }
    }

    private fun Cursor.toTransaction() = Transaction(
        transactionId = getInt(getColumnIndexOrThrow("TransactionID")),
        userId = getInt(getColumnIndexOrThrow("UserId")),
        concertId = getInt(getColumnIndexOrThrow("ConcertId")),
        quantity = getInt(getColumnIndexOrThrow("Quantity")),
        concertTitle = getString(getColumnIndexOrThrow("Title")),
        venue = getString(getColumnIndexOrThrow("Venue")),
        date = getString(getColumnIndexOrThrow("Date")),
        image = getString(getColumnIndexOrThrow("Image"))
    )

    private fun Cursor.toUser() = User(
        userId = getInt(getColumnIndexOrThrow("UserID")),
        email = getString(getColumnIndexOrThrow("Email")),
        username = getString(getColumnIndexOrThrow("Username")),
        phoneNumber = getString(getColumnIndexOrThrow("PhoneNumber")),
        password = getString(getColumnIndexOrThrow("Password"))
    )

    private fun Cursor.toConcert() = Concert(
        concertId = getInt(getColumnIndexOrThrow("ConcertID")),
        title = getString(getColumnIndexOrThrow("Title")),
        artist = getString(getColumnIndexOrThrow("Artist")),
        venue = getString(getColumnIndexOrThrow("Venue")),
        city = getString(getColumnIndexOrThrow("City")),
        latitude = getDouble(getColumnIndexOrThrow("Latitude")),
        longitude = getDouble(getColumnIndexOrThrow("Longitude")),
        date = getString(getColumnIndexOrThrow("Date")),
        price = getInt(getColumnIndexOrThrow("Price")),
        image = getString(getColumnIndexOrThrow("Image")),
        description = getString(getColumnIndexOrThrow("Description")),
        stock = getInt(getColumnIndexOrThrow("Stock"))
    )
}