// 2. MainActivity.kt
package com.example.sqlitefirebase

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import java.util.UUID

class MainActivity : AppCompatActivity() {
    private lateinit var listView: ListView
    private lateinit var swipe: SwipeRefreshLayout
    private lateinit var adapter: ArrayAdapter<String>
    private val userList = mutableListOf<String>()
    private val userMap = mutableListOf<User>()
    private lateinit var dbHelper: DatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        dbHelper = DatabaseHelper(this)
        listView = findViewById(R.id.list)
        swipe = findViewById(R.id.swipe)
        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, userList)
        listView.adapter = adapter

        swipe.setOnRefreshListener {
            syncFromServer()
        }

        findViewById<com.google.android.material.floatingactionbutton.FloatingActionButton>(R.id.fabAdd)
            .setOnClickListener { showUserForm(null) }

        listView.setOnItemClickListener { _, _, position, _ ->
            showUserForm(userMap[position])
        }

        listView.setOnItemLongClickListener { _, _, position, _ ->
            val user = userMap[position]
            AlertDialog.Builder(this)
                .setTitle("Hapus Data")
                .setMessage("Hapus ${user.name}?")
                .setPositiveButton("Hapus") { _, _ ->
                    user.id?.let {
                        dbHelper.deleteUser(it)
                        FirebaseClient.deleteUser(it)
                    }

                    fetchUsers()
                }
                .setNegativeButton("Batal", null)
                .show()
            true
        }

        fetchUsers()
    }

    private fun fetchUsers() {
        swipe.isRefreshing = true
        val users = dbHelper.getAllUsers()
        userList.clear()
        userMap.clear()
        users.forEach {
            userMap.add(it)
            userList.add("${it.name}, ${it.email}")
        }
        adapter.notifyDataSetChanged()
        swipe.isRefreshing = false
    }

    private fun showUserForm(user: User?) {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.form, null)
        val editName = dialogView.findViewById<EditText>(R.id.editName)
        val editEmail = dialogView.findViewById<EditText>(R.id.editEmail)

        if (user != null) {
            editName.setText(user.name)
            editEmail.setText(user.email)
        }

        AlertDialog.Builder(this)
            .setTitle(if (user == null) "Tambah User" else "Edit User")
            .setView(dialogView)
            .setPositiveButton("Simpan") { _, _ ->
                val name = editName.text.toString()
                val email = editEmail.text.toString()
                if (user == null) {
                    val id = UUID.randomUUID().toString()
                    val newUser = User(id, name, email)

                    dbHelper.insertUser(newUser)
                    FirebaseClient.insertUser(newUser){}
                    fetchUsers()
                } else {
                    val updatedUser = User(user.id, name, email)
                    dbHelper.updateUser(updatedUser)
                    user.id?.let {
                        FirebaseClient.updateUser(it, updatedUser)
                    }
                    fetchUsers()
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun syncFromServer() {
        swipe.isRefreshing = true
        FirebaseClient.getUsers { users ->
            val db = dbHelper.writableDatabase
            db.execSQL("DELETE FROM users")
            users.forEach {
                dbHelper.insertUser(it)
            }
            fetchUsers()
        }
    }
}