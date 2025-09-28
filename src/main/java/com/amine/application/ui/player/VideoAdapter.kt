package com.amine.application.ui.player

import android.view.LayoutInflater
import android.view.View // <--- استيراد View
import android.view.ViewGroup
import android.widget.ProgressBar // <--- استيراد ProgressBar
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.amine.application.R
import com.amine.application.databinding.VideoItemBinding // تأكد أن هذا Binding لكلاس video_item.xml
import com.bumptech.glide.Glide
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


class VideoAdapter(
    private val onVideoClick: (Video) -> Unit
) : ListAdapter<Video, VideoAdapter.VideoViewHolder>(VideoDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VideoViewHolder {
        val binding = VideoItemBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return VideoViewHolder(binding, onVideoClick)
    }

    override fun onBindViewHolder(holder: VideoViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class VideoViewHolder(
        private val binding: VideoItemBinding, // يجب أن يحتوي binding على videoProgressBar
        private val onVideoClick: (Video) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {


        private val progressBar: ProgressBar = binding.videoProgressBar

        fun bind(video: Video) {
            // العنوان (نحذف الامتداد .mp4 مثلاً)
            binding.videoTitle.text = video.title.substringBeforeLast('.')

            // التاريخ
            binding.videoDateAdded.text = SimpleDateFormat(
                "dd MMMM yyyy",
                Locale.getDefault()
            ).format(Date(video.dateAdded * 1000))

            // الصورة المصغرة
            Glide.with(binding.root.context)
                .load(video.contentUri)
                .centerCrop()
                .placeholder(R.drawable.ic_video_placeholder) // تأكد من وجود هذا الـ drawable
                .into(binding.videoThumbnail)

            // --- تحديث شريط التقدم ---
            if (video.totalDurationMs > 0 && video.lastWatchedPositionMs > 0) {
                progressBar.visibility = View.VISIBLE
                // حساب النسبة المئوية للتقدم
                val progressPercentage = (video.lastWatchedPositionMs.toFloat() / video.totalDurationMs.toFloat() * 100).toInt()
                // تأكد أن قيمة التقدم ضمن النطاق المسموح به (0-100 إذا كان max للـ ProgressBar هو 100)
                progressBar.progress = progressPercentage.coerceIn(0, 100)
            } else {
                // إذا لم يكن هناك تقدم أو مدة، أخفِ الشريط واضبط التقدم على صفر
                progressBar.visibility = View.GONE
                progressBar.progress = 0
            }
            // -------------------------

            // كليك على الفيديو
            binding.root.setOnClickListener { onVideoClick(video) }
        }
    }
}

// DiffUtil للمقارنة بين العناصر
class VideoDiffCallback : DiffUtil.ItemCallback<Video>() {
    override fun areItemsTheSame(oldItem: Video, newItem: Video): Boolean =
        oldItem.id == newItem.id

    override fun areContentsTheSame(oldItem: Video, newItem: Video): Boolean =

        oldItem == newItem
}

