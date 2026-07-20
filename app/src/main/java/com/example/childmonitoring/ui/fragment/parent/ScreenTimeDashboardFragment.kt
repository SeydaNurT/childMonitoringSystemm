/*package com.example.childmonitoring.ui.fragment.parent

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.childmonitoring.data.entitity.AppUsageInfo
import com.example.childmonitoring.databinding.FragmentScreenTimeDashboardBinding
import com.example.childmonitoring.ui.adapter.AppUsageAdapter
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class ScreenTimeDashboardFragment : Fragment() {

    private var _binding: FragmentScreenTimeDashboardBinding? = null
    private val binding get() = _binding!!

    private val args: ScreenTimeDashboardFragmentArgs by navArgs()
    private val db = FirebaseFirestore.getInstance()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentScreenTimeDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.rvAppUsage.layoutManager = LinearLayoutManager(requireContext())
        observeUsage()
    }

    private fun observeUsage() {

        db.collection("users").document(args.childUid)
            .collection("appUsage")
            .orderBy("usageMinutesToday", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->

                if (error != null) {
                    Log.e("PARENT_USAGE", error.message ?: "")
                    return@addSnapshotListener
                }

                if (snapshot == null) return@addSnapshotListener

                Log.d("PARENT_USAGE", "Document count = ${snapshot.documents.size}")
                Log.d("PARENT_USAGE", "childUid = ${args.childUid}")

                val usageList = snapshot.documents.mapNotNull {
                    it.toObject(AppUsageInfo::class.java)
                }

                val totalMinutes = usageList.sumOf { it.usageMinutesToday }
                binding.tvTotalScreenTime.text = "Total: $totalMinutes min today"

                binding.rvAppUsage.adapter = AppUsageAdapter(usageList) { appUsage ->
                    val action =
                        ScreenTimeDashboardFragmentDirections
                            .actionScreenTimeDashboardFragmentToSetTimeLimitFragment(
                                args.childUid,
                                appUsage.packageName,
                                appUsage.appName
                            )

                    findNavController().navigate(action)
                }
            }
    }



    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

 */