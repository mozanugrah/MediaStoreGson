package id.ac.polbeng.depandienda.mediastoregson.ui

import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.snackbar.Snackbar
import id.ac.polbeng.depandienda.mediastoregson.R
import id.ac.polbeng.depandienda.mediastoregson.data.User
import id.ac.polbeng.depandienda.mediastoregson.data.UserRepository
import id.ac.polbeng.depandienda.mediastoregson.databinding.ActivityMainBinding
import id.ac.polbeng.depandienda.mediastoregson.viewmodel.UserViewModel
import id.ac.polbeng.depandienda.mediastoregson.viewmodel.UserViewModelFactory

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var viewModel: UserViewModel
    private lateinit var adapter: UserAdapter

    // Launcher untuk Export file JSON menggunakan Storage Access Framework
    private val exportLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let {
            viewModel.exportToUri(it)
            Toast.makeText(this, "Export berhasil", Toast.LENGTH_SHORT).show()
        }
    }

    // Launcher untuk Import file JSON menggunakan Storage Access Framework
    private val importLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { fileUri ->
            AlertDialog.Builder(this)
                .setTitle("Import Data")
                .setMessage("Pilih metode import:")
                .setNegativeButton("Replace") { _, _ ->
                    viewModel.importFromUri(fileUri)
                    Toast.makeText(this, "Replace berhasil", Toast.LENGTH_SHORT).show()
                }
                .setPositiveButton("Merge") { _, _ ->
                    viewModel.mergeImport(fileUri)
                    Snackbar.make(binding.root, "Merge berhasil", Snackbar.LENGTH_SHORT).show()
                }
                .setNeutralButton("Batal", null)
                .show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val repository = UserRepository(applicationContext)
        val factory = UserViewModelFactory(repository)
        viewModel = ViewModelProvider(this, factory)[UserViewModel::class.java]

        setupRecyclerView()
        setupListeners()

        // Observasi perubahan data user
        viewModel.users.observe(this) { users ->
            adapter.submitList(users)
        }

        // Muat data awal dari MediaStore
        viewModel.loadUsers()
    }

    private fun setupRecyclerView() {
        adapter = UserAdapter(
            onEdit = { user ->
                binding.etId.setText(user.id)
                binding.etName.setText(user.name)
                binding.etEmail.setText(user.email)
                binding.btnAdd.text = getString(R.string.update)
            },
            onDelete = { user ->
                AlertDialog.Builder(this)
                    .setTitle("Hapus Data")
                    .setMessage("Yakin ingin menghapus user dengan id:\n${user.id}?")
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
    }

    private fun setupListeners() {
        // Tombol Add / Update
        binding.btnAdd.setOnClickListener {
            val name = binding.etName.text.toString().trim()
            val email = binding.etEmail.text.toString().trim()

            if (name.isEmpty() || email.isEmpty()) {
                Toast.makeText(this, "Nama dan Email wajib diisi", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val currentId = binding.etId.text.toString()
            if (currentId.isEmpty()) {
                val newUser = User(name = name, email = email)
                viewModel.addOrUpdate(newUser)
            } else {
                val updatedUser = User(id = currentId, name = name, email = email)
                viewModel.addOrUpdate(updatedUser)
                binding.btnAdd.text = getString(R.string.add)
            }

            clearInputs()
        }

        // Tombol Export
        binding.btnExport.setOnClickListener {
            exportLauncher.launch("user.json")
        }

        // Tombol Import
        binding.btnImport.setOnClickListener {
            importLauncher.launch(arrayOf("application/json", "*/*"))
        }
    }

    private fun clearInputs() {
        binding.etId.text.clear()
        binding.etName.text.clear()
        binding.etEmail.text.clear()
    }
}
