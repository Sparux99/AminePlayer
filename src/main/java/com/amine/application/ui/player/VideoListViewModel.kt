package com.amine.application.ui.player

import android.app.Application
import android.content.ContentUris
import android.content.Context // <--- أضف هذا
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.text.contains

// افترض أن Video.kt و SortType enum معرفان

class VideoListViewModel(application: Application) : AndroidViewModel(application) {

    private val _videos = MutableLiveData<List<Video>>()
    val videos: LiveData<List<Video>> = _videos

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    private var fullVideoList = listOf<Video>() // تم تغيير الاسم ليكون أوضح
    private var currentSortType = SortType.DATE_DESC

    // ---  SharedPreferences لقراءة تقدم الفيديوهات ---
    // اسم الملف يجب أن يتطابق مع الاسم المستخدم في PlayerActivity (عادة "VideoProgress")
    private val videoProgressPrefs =
        application.getSharedPreferences("VideoProgress", Context.MODE_PRIVATE)
    // ----------------------------------------------------

    fun loadVideos() {
        _isLoading.value = true
        viewModelScope.launch(Dispatchers.IO) { // تم تغيير Dispatchers.Main إلى IO هنا للجلب
            val videoListResult = fetchVideosFromDevice()
            fullVideoList = videoListResult
            withContext(Dispatchers.Main) { // العودة إلى Main thread لتحديث LiveData
                _videos.value = fullVideoList
                _isLoading.value = false
            }
        }
    }

    private fun fetchVideosFromDevice(): List<Video> {
        val videoList = mutableListOf<Video>()
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION, //  <--- أنت تقرأه بالفعل
            MediaStore.Video.Media.DATE_ADDED
            // يمكنك إضافة MediaStore.Video.Media.SIZE إذا أردت الحجم
        )
        val sortOrder = "${MediaStore.Video.Media.DATE_ADDED} DESC"

        getApplication<Application>().contentResolver.query(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            projection, null, null, sortOrder
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val title = cursor.getString(titleCol)
                val durationMs = cursor.getLong(durCol) //  <--- هذه هي مدة الفيديو بالمللي ثانية
                val dateAdded = cursor.getLong(dateCol)
                val contentUri = ContentUris.withAppendedId(
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id
                )

                // ---  قراءة آخر موضع مشاهدة من SharedPreferences ---
                val videoIdStringForPrefs = contentUri.toString().hashCode().toString()
                val lastPositionMs = videoProgressPrefs.getLong("lastPos_$videoIdStringForPrefs", 0L)
                // ----------------------------------------------------


                videoList.add(
                    Video(
                        id = id,
                        title = title,
                        contentUri = contentUri,
                        dateAdded = dateAdded,
                        totalDurationMs = durationMs,
                        lastWatchedPositionMs = lastPositionMs,
                        size = 0,
                    )
                )
                // إذا كان Video.kt لديك يحتوي على 5 معاملات فقط والمعامل الخامس هو totalDurationMs
                //videoList.add(Video(id, title, contentUri, dateAdded, durationMs))
                // ثم ستحتاج إلى إضافة lastWatchedPositionMs إلى Video.kt وVideoAdapter لاحقًا
            }
        }
        return videoList
    }

    private var currentQuery: String? = null

    fun filterVideos(query: String?) {
        currentQuery = query // احفظ نص البحث الحالي
        val listToFilter = fullVideoList
        val filteredList = if (query.isNullOrBlank()) {
            listToFilter
        } else {
            listToFilter.filter { it.title.contains(query, ignoreCase = true) }
        }
        // بعد الفلترة، قم بتطبيق الفرز الحالي
        _videos.value = sortList(filteredList, currentSortType)
    }

    fun sortVideos(sortType: SortType) {
        currentSortType = sortType
        val listToReSort: List<Video>

        // أعد تطبيق الفلترة الحالية (إذا وجدت) قبل الفرز
        if (currentQuery.isNullOrBlank()) {
            listToReSort = fullVideoList
        } else {
            listToReSort = fullVideoList.filter { it.title.contains(currentQuery!!, ignoreCase = true) }
        }
        _videos.value = sortList(listToReSort, sortType)
    }

    private fun sortList(list: List<Video>, sortType: SortType): List<Video> {
        return when (sortType) {
            SortType.DATE_DESC -> list.sortedByDescending { it.dateAdded }
            SortType.DATE_ASC -> list.sortedBy { it.dateAdded }
            SortType.NAME_ASC -> list.sortedBy { it.title.lowercase() }
            SortType.NAME_DESC -> list.sortedByDescending { it.title.lowercase() }
        }
    }
}

enum class SortType { // تأكد أن هذا الـ enum موجود
    DATE_DESC, DATE_ASC, NAME_ASC, NAME_DESC
}

    