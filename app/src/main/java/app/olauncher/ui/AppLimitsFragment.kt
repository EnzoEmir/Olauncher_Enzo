package app.olauncher.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import app.olauncher.MainViewModel
import app.olauncher.R
import app.olauncher.data.AppLimits
import app.olauncher.data.Constants
import app.olauncher.data.Prefs
import app.olauncher.databinding.FragmentAppLimitsBinding
import app.olauncher.databinding.ItemAppLimitBinding
import app.olauncher.helper.showPopupMenu
import app.olauncher.helper.showToast

/**
 * Daily app limits: the apps that have one, with their time.
 * Tap a row to change its time, long press it to remove the limit.
 */
class AppLimitsFragment : BaseFragment() {

    private lateinit var prefs: Prefs
    private val viewModel: MainViewModel by activityViewModels()

    private var _binding: FragmentAppLimitsBinding? = null
    private val binding get() = _binding!!

    // For "10 min left" and "time is up" while a limited app is open. Denying it keeps the limits working.
    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAppLimitsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        prefs = Prefs(requireContext())
        binding.addAppLimit.setOnClickListener { pickApp() }
        populateLimits()

        // Back from the app picker: ask how long the new app gets. Otherwise, ask for notifications.
        if (viewModel.pendingAppLimitPackage == null) askNotificationPermission()
        viewModel.pendingAppLimitPackage?.let { appPackage ->
            viewModel.pendingAppLimitPackage = null
            val anchor = binding.limitsList.findViewWithTag<View>(appPackage) ?: return@let
            anchor.post {
                if (_binding != null) showDurationMenu(appPackage, anchor)
            }
        }
    }

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        if (!granted) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun pickApp() {
        viewModel.getAppList(true)
        findNavController().navigate(
            R.id.action_appLimitsFragment_to_appListFragment,
            bundleOf(Constants.Key.FLAG to Constants.FLAG_SET_APP_LIMIT)
        )
    }

    private fun populateLimits() {
        binding.limitsList.removeAllViews()
        prefs.appLimits
            .map { (appPackage, minutes) -> Triple(appPackage, appLabel(appPackage), minutes) }
            .sortedBy { it.second.lowercase() }
            .forEach { (appPackage, label, minutes) ->
                val row = ItemAppLimitBinding.inflate(layoutInflater, binding.limitsList, false)
                row.limitAppName.text = label
                row.limitValue.text = AppLimits.formatMinutes(minutes.toLong())
                row.limitValue.tag = appPackage
                row.root.setOnClickListener { showDurationMenu(appPackage, row.limitValue) }
                row.root.setOnLongClickListener {
                    removeLimit(appPackage)
                    true
                }
                binding.limitsList.addView(row.root)
            }
    }

    private fun showDurationMenu(appPackage: String, anchor: View) {
        anchor.showPopupMenu(
            configure = { menu ->
                AppLimits.DURATIONS_MINUTES.forEachIndexed { order, minutes ->
                    menu.add(Menu.NONE, minutes, order, AppLimits.formatMinutes(minutes.toLong()))
                }
                menu.add(Menu.NONE, 0, AppLimits.DURATIONS_MINUTES.size, getString(R.string.no_limit))
            }
        ) { item ->
            if (item.itemId == 0) {
                removeLimit(appPackage)
            } else {
                prefs.setAppLimitMinutes(appPackage, item.itemId)
                populateLimits()
            }
        }
    }

    private fun removeLimit(appPackage: String) {
        prefs.setAppLimitMinutes(appPackage, 0)
        populateLimits()
        requireContext().showToast(getString(R.string.app_limit_removed))
    }

    // The name shown in the drawer: the user's rename if any, else the app's own label
    private fun appLabel(appPackage: String): String {
        prefs.getAppRenameLabel(appPackage).takeIf { it.isNotBlank() }?.let { return it }
        return try {
            val packageManager = requireContext().packageManager
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(appPackage, 0)).toString()
        } catch (_: Exception) {
            appPackage // Uninstalled: show the package so the limit can still be removed
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
