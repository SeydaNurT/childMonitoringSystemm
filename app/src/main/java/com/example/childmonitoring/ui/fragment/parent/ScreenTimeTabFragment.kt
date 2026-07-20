package com.example.childmonitoring.ui.fragment.parent

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.Lifecycle
import androidx.navigation.fragment.navArgs
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.example.childmonitoring.databinding.FragmentScreenTimeTabBinding
import com.google.android.material.tabs.TabLayoutMediator

class ScreenTimeTabFragment : Fragment() {

    private var _binding: FragmentScreenTimeTabBinding? = null
    private val binding get() = _binding!!

    private val args: ScreenTimeTabFragmentArgs by navArgs()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentScreenTimeTabBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        (requireActivity() as AppCompatActivity).setSupportActionBar(binding.toolbarScreenTime)

        val pagerAdapter = ScreenTimePagerAdapter(childFragmentManager, lifecycle, args.childUid)
        binding.viewPagerScreenTime.adapter = pagerAdapter

        TabLayoutMediator(binding.tabLayoutScreenTime, binding.viewPagerScreenTime) { tab, position ->
            tab.text = if (position == 0) "Daily" else "Weekly"
        }.attach()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

class ScreenTimePagerAdapter(
    fragmentManager: FragmentManager,
    lifecycle: Lifecycle,
    private val childUid: String
) : FragmentStateAdapter(fragmentManager, lifecycle) {

    override fun getItemCount(): Int = 2

    override fun createFragment(position: Int): Fragment {
        return if (position == 0) {
            DailyScreenTimeFragment.newInstance(childUid)
        } else {
            WeeklyScreenTimeFragment.newInstance(childUid)
        }
    }
}