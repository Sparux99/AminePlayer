package com.amine.application.ui.player

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.*
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.widget.SearchView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.amine.application.databinding.FragmentVideoListBinding
import com.amine.application.R
import com.amine.application.ui.videoplayer.PlayerActivity

class VideoListFragment : Fragment() {

    private var _binding: FragmentVideoListBinding? = null
    private val binding get() = _binding!!

    private val viewModel: VideoListViewModel by viewModels()
    private lateinit var videoAdapter: VideoAdapter

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                viewModel.loadVideos()
            } else {
                Toast.makeText(requireContext(), "Permission denied!", Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentVideoListBinding.inflate(inflater, container, false)
        setHasOptionsMenu(true) // ضروري لإظهار القائمة في الشريط العلوي
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        observeViewModel()
        checkPermissionAndLoadVideos()
    }

    private fun setupRecyclerView() {
        videoAdapter = VideoAdapter { video ->

            val intent = Intent(requireContext(), PlayerActivity::class.java).apply {
                data = video.contentUri
            }
            startActivity(intent)
        }
        binding.videosRecyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.videosRecyclerView.adapter = videoAdapter
    }


    private fun observeViewModel() {
        viewModel.videos.observe(viewLifecycleOwner) { videos ->
            videoAdapter.submitList(videos) // استخدم submitList مع ListAdapter
        }
        viewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            binding.loadingIndicator.visibility = if (isLoading) View.VISIBLE else View.GONE
        }
    }

    private fun checkPermissionAndLoadVideos() {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_VIDEO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        if (ContextCompat.checkSelfPermission(requireContext(), permission) == PackageManager.PERMISSION_GRANTED) {
            viewModel.loadVideos()
        } else {
            requestPermissionLauncher.launch(permission)
        }
    }



    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        inflater.inflate(R.menu.main, menu) // السطر 95 (بناءً على ملفك السابق)
        val searchItem = menu.findItem(R.id.action_search) // هذا هو السطر 96 (بناءً على ملفك السابق)
        val searchView = searchItem.actionView as SearchView // وهذا السطر 97 (بناءً على ملفك السابق)
        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?) = false
            override fun onQueryTextChange(newText: String?): Boolean {
                viewModel.filterVideos(newText)
                return true
            }
        })
    }



    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        val sortType = when (item.itemId) {
            R.id.sort_by_date_desc -> SortType.DATE_DESC
            R.id.sort_by_date_asc -> SortType.DATE_ASC
            R.id.sort_by_name_asc -> SortType.NAME_ASC
            R.id.sort_by_name_desc -> SortType.NAME_DESC
            else -> null
        }
        sortType?.let {
            viewModel.sortVideos(it)
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null // منع تسريب الذاكرة
    }
}