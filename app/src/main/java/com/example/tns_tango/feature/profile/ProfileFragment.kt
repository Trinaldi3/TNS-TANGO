package com.example.tns_tango.feature.profile

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.example.tns_tango.R
import com.example.tns_tango.core.session.SessionManager
import com.example.tns_tango.core.ui.applySystemBarInsets
import com.example.tns_tango.data.remote.SipekaSupabaseClient
import com.example.tns_tango.databinding.FragmentProfileBinding
import com.example.tns_tango.databinding.ItemProfileMenuBinding
import com.example.tns_tango.feature.about.AboutActivity
import com.example.tns_tango.feature.auth.LoginActivity
import com.example.tns_tango.feature.owner.OwnerToolsActivity
import com.example.tns_tango.feature.website.WebViewActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.util.concurrent.Executors

/**
 * Tab 4 "Profil": profil PENGGUNA yang sedang login (nama, role, email, no. HP, alamat)
 * beserta daftar menu: Edit Profil, Ubah Kata Sandi, Pengaturan, Panel Pengelola (Owner),
 * Website Sawit, Bantuan & FAQ, Profil Developer, dan tombol Keluar.
 * File: app/src/main/java/com/example/tns_tango/feature/profile/ProfileFragment.kt
 * Isi teks ada di res/values/strings_profile.xml.
 *
 * Alur kode:
 * onViewCreated -> tampilkan data sesi -> addMenuRows() (menu Akun + Lainnya)
 *   -> onResume / onHiddenChanged -> loadProfile() -> SipekaSupabaseClient.getProfile() -> showProfile()
 *   -> menu diklik -> startActivity(halaman tujuan)
 *   -> btnLogout diklik -> onLogoutClicked() -> showLogoutDialog() -> logout() -> LoginActivity
 */
class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private lateinit var session: SessionManager
    private val executor = Executors.newSingleThreadExecutor()

    /** Satu baris menu: ikon, judul, keterangan, dan aksi saat diketuk. */
    private data class MenuRow(
        @DrawableRes val icon: Int,
        @StringRes val title: Int,
        @StringRes val desc: Int,
        val onClick: () -> Unit
    )

    /** Buat tampilan dari fragment_profile.xml. */
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    /** Pasang header, data sesi, daftar menu, dan tombol Keluar. */
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        session = SessionManager(requireContext())
        binding.pageHeader.tvPageTitle.setText(R.string.title_profile)
        binding.pageHeader.root.applySystemBarInsets(top = true)

        showSessionIdentity()
        addMenuRows()
        binding.btnLogout.setOnClickListener { onLogoutClicked() }
    }

    /** Muat ulang profil setiap halaman kembali terlihat (misalnya selesai Edit Profil). */
    override fun onResume() {
        super.onResume()
        loadProfile()
    }

    /** Tab ini hanya di-show/hide oleh MainActivity, jadi onResume tidak terpanggil saat pindah tab. */
    override fun onHiddenChanged(hidden: Boolean) {
        super.onHiddenChanged(hidden)
        if (!hidden) loadProfile()
    }

    /** Tampilkan data yang sudah ada di sesi lebih dulu supaya halaman tidak kosong saat loading. */
    private fun showSessionIdentity() {
        val name = session.getDisplayName().ifBlank { session.getUsername().substringBefore("@") }
        binding.tvName.text = name
        binding.tvAvatar.text = initialsOf(name)
        binding.tvEmail.text = session.getUsername()
        binding.tvRole.setText(roleLabel(session.getRole()))
        binding.tvUsername.setText(R.string.profile_empty_value)
        binding.tvHp.setText(R.string.profile_empty_value)
        binding.tvAlamat.setText(R.string.profile_empty_value)
    }

    /** Isi dua daftar menu: bagian Akun dan bagian Lainnya. Panel Pengelola hanya untuk Owner. */
    private fun addMenuRows() {
        val akun = mutableListOf(
            MenuRow(R.drawable.ic_edit, R.string.menu_edit_profil, R.string.menu_edit_profil_desc) {
                open(EditProfilActivity::class.java)
            },
            MenuRow(R.drawable.ic_lock, R.string.menu_ubah_password, R.string.menu_ubah_password_desc) {
                open(UbahPasswordActivity::class.java)
            },
            MenuRow(R.drawable.ic_settings, R.string.menu_pengaturan, R.string.menu_pengaturan_desc) {
                open(PengaturanActivity::class.java)
            }
        )
        if (session.isOwner()) {
            akun.add(
                MenuRow(R.drawable.ic_chart, R.string.menu_owner, R.string.menu_owner_desc) {
                    open(OwnerToolsActivity::class.java)
                }
            )
        }
        addRows(binding.menuAkun, akun)

        addRows(
            binding.menuLainnya,
            listOf(
                MenuRow(R.drawable.ic_web, R.string.menu_website, R.string.menu_website_desc) {
                    open(WebViewActivity::class.java)
                },
                MenuRow(R.drawable.ic_help, R.string.menu_bantuan, R.string.menu_bantuan_desc) {
                    open(BantuanActivity::class.java)
                },
                MenuRow(R.drawable.ic_info, R.string.menu_about, R.string.menu_about_desc) {
                    open(AboutActivity::class.java)
                },
                MenuRow(R.drawable.ic_code, R.string.menu_developer, R.string.menu_developer_desc) {
                    open(DeveloperActivity::class.java)
                }
            )
        )
    }

    /** Pasang baris menu ke [container], dengan garis tipis di antara baris. */
    private fun addRows(container: LinearLayout, rows: List<MenuRow>) {
        container.removeAllViews()
        rows.forEachIndexed { index, row ->
            val item = ItemProfileMenuBinding.inflate(layoutInflater, container, false)
            item.ivIcon.setImageResource(row.icon)
            item.tvTitle.setText(row.title)
            item.tvDesc.setText(row.desc)
            item.root.setOnClickListener { row.onClick() }
            container.addView(item.root)

            if (index < rows.lastIndex) {
                val line = View(requireContext()).apply {
                    setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.sipeka_neutral_200))
                }
                val params = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1).apply {
                    marginStart = (16 * resources.displayMetrics.density).toInt()
                    marginEnd = (16 * resources.displayMetrics.density).toInt()
                }
                container.addView(line, params)
            }
        }
    }

    /** Buka halaman tujuan menu. */
    private fun open(target: Class<*>) {
        startActivity(Intent(requireContext(), target))
    }

    /** Ambil profil terbaru dari Supabase (jalan di background thread). */
    private fun loadProfile() {
        if (_binding == null) return
        val token = session.getAccessToken()
        val userId = session.getUserId()
        if (token.isBlank() || userId.isBlank()) {
            binding.tvProfileStatus.visibility = View.VISIBLE
            return
        }
        executor.execute {
            val result = runCatching { SipekaSupabaseClient.getProfile(token, userId) }
            activity?.runOnUiThread {
                if (_binding == null) return@runOnUiThread
                result
                    .onSuccess { showProfile(it) }
                    .onFailure { binding.tvProfileStatus.visibility = View.VISIBLE }
            }
        }
    }

    /** Tampilkan profil hasil Supabase di kartu identitas dan kartu info akun. */
    private fun showProfile(profile: SipekaSupabaseClient.ProfileRow) {
        binding.tvProfileStatus.visibility = View.GONE
        session.saveDisplayName(profile.namaLengkap)

        val name = profile.namaLengkap.ifBlank { profile.username.ifBlank { session.getUsername().substringBefore("@") } }
        binding.tvName.text = name
        binding.tvAvatar.text = initialsOf(name)
        binding.tvEmail.text = profile.email.ifBlank { session.getUsername() }
        binding.tvRole.setText(roleLabel(profile.role))

        binding.tvUsername.text = profile.username.ifBlank { getString(R.string.profile_empty_value) }
        binding.tvHp.text = profile.noHp.ifBlank { getString(R.string.profile_empty_value) }
        binding.tvAlamat.text = profile.alamat.ifBlank { getString(R.string.profile_empty_value) }
    }

    /** Dua huruf awal dari nama, misalnya "Tri Naldi" menjadi "TN". */
    private fun initialsOf(name: String): String {
        val letters = name.trim().split(" ").filter { it.isNotBlank() }.take(2).map { it.first().uppercaseChar() }
        return if (letters.isEmpty()) "?" else letters.joinToString("")
    }

    /** Teks badge peran dari kode role di database. */
    @StringRes
    private fun roleLabel(role: String): Int =
        if (role == SessionManager.ROLE_OWNER) R.string.profile_role_owner else R.string.profile_role_petani

    /** Tombol Keluar: tampilkan dialog konfirmasi, kecuali dimatikan di Pengaturan. */
    private fun onLogoutClicked() {
        if (session.isConfirmLogout()) showLogoutDialog() else logout()
    }

    /** Dialog konfirmasi: Batal atau Keluar. */
    private fun showLogoutDialog() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.logout_title)
            .setMessage(R.string.logout_message)
            .setNegativeButton(R.string.logout_cancel, null)
            .setPositiveButton(R.string.logout_confirm) { _, _ -> logout() }
            .show()
    }

    /** Hapus isLogin di SharedPreferences, lalu buka Login dan kosongkan tumpukan halaman. */
    private fun logout() {
        session.logout()
        val intent = Intent(requireContext(), LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
    }

    /** Lepas binding agar tidak bocor. */
    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    /** Hentikan thread jaringan. */
    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }
}
