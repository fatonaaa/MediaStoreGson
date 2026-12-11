package com.example.mediastoregson.ui

import android.app.AlertDialog
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.mediastoregson.data.User
import com.example.mediastoregson.data.UserRepository
import com.example.mediastoregson.databinding.ActivityMainBinding
import com.example.mediastoregson.viewmodel.UserViewModel
import com.example.mediastoregson.viewmodel.UserViewModelFactory
import com.google.android.material.snackbar.Snackbar

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: UserViewModel by viewModels {
        UserViewModelFactory(UserRepository(this))
    }

    private var pendingImportUri: Uri? = null

    private val exportLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let { viewModel.exportToUri(it) }
    }

    private val importLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            pendingImportUri = it
            showImportMethodDialog()
        }
    }

    private fun showImportMethodDialog() {
        val uri = pendingImportUri ?: return
        AlertDialog.Builder(this)
            .setTitle("Import Data")
            .setMessage("Pilih metode import:")
            .setPositiveButton("Replace") { _, _ ->
                viewModel.importFromUri(uri)
                Toast.makeText(this, "Import berhasil", Toast.LENGTH_SHORT).show()
            }
            .setNeutralButton("Merge") { _, _ ->
                viewModel.mergeImport(uri)
                Toast.makeText(this, "Merge berhasil", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val adapter = UserAdapter(
            onEdit = { user ->
                binding.etId.setText(user.id)
                binding.etName.setText(user.name)
                binding.etEmail.setText(user.email)
                binding.btnAdd.text = "Update"
            },
            onDelete = { user ->
                AlertDialog.Builder(this)
                    .setTitle("Hapus Data")
                    .setMessage("Yakin ingin menghapus user dengan id: ${user.id}?")
                    .setPositiveButton("Ya") { _, _ ->
                        viewModel.deleteUser(user)
                        Snackbar.make(binding.root, "Data berhasil dihapus", Snackbar.LENGTH_LONG)
                            .setAction("UNDO") {
                                viewModel.undoDelete()
                            }.show()
                    }
                    .setNegativeButton("Batal", null)
                    .show()
            }
        )

        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter

        viewModel.users.observe(this) { users ->
            adapter.submitList(users)
        }

        viewModel.loadUsers()

        binding.btnAdd.setOnClickListener {
            val id = binding.etId.text.toString().trim()
            val name = binding.etName.text.toString().trim()
            val email = binding.etEmail.text.toString().trim()

            if (name.isEmpty() || email.isEmpty()) {
                Toast.makeText(this, "Name and Email cannot be empty", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val user = if (id.isEmpty()) {
                User(name = name, email = email)
            } else {
                User(id = id, name = name, email = email)
            }

            viewModel.addOrUpdate(user)

            binding.etId.text.clear()
            binding.etName.text.clear()
            binding.etEmail.text.clear()
            binding.btnAdd.text = "Add"
        }

        binding.btnExport.setOnClickListener {
            exportLauncher.launch("users.json")
        }

        binding.btnImport.setOnClickListener {
            importLauncher.launch(arrayOf("application/json"))
        }
    }
}
