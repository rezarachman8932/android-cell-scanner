package com.app.pillar.ui.view.session

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.app.pillar.databinding.ActivitySessionListBinding
import org.koin.androidx.viewmodel.ext.android.viewModel

class SessionActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySessionListBinding
    private val viewModel: SessionViewModel by viewModel()
    private lateinit var adapter: SessionListAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivitySessionListBinding.inflate(layoutInflater)
        setContentView(binding.rootLayout)

        binding.listSession.layoutManager = LinearLayoutManager(this)

        viewModel.sessions.observe(this) { list ->
            adapter = SessionListAdapter(list)
            binding.listSession.adapter = adapter
        }

        viewModel.loadSessions()
    }

}