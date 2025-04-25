// 3. FirebaseClient.kt
package com.example.sqlitefirebase

import com.google.firebase.database.*
import com.google.firebase.database.ktx.database
import com.google.firebase.ktx.Firebase
import java.util.*

data class User(val id: String? = null, val name: String = "", val email: String = "")

object FirebaseClient {

    private val database: DatabaseReference = Firebase.database.reference.child("users")

    fun insertUser(user: User, callback: () -> Unit) {
        val id = user.id ?: return  // pastikan ID tidak null
        database.child(id).setValue(user)
            .addOnSuccessListener { callback() }
    }

    fun updateUser(id: String, user: User) {
        database.child(id).setValue(user)
    }

    fun deleteUser(id: String) {
        database.child(id).removeValue()
    }

    fun getUsers(callback: (List<User>) -> Unit) {
        database.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val users = mutableListOf<User>()
                snapshot.children.forEach {
                    val user = it.getValue(User::class.java)
                    user?.let { users.add(it) }
                }
                callback(users)
            }

            override fun onCancelled(error: DatabaseError) {}
        })
    }
}