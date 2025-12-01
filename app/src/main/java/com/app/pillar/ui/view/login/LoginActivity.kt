package com.app.pillar.ui.view.login

import android.os.Bundle
import com.app.pillar.databinding.ActivityLoginBinding
import com.app.pillar.ui.view.base.BaseActivity

class LoginActivity : BaseActivity<ActivityLoginBinding>() {

    override fun inflateBinding(): ActivityLoginBinding {
        return ActivityLoginBinding.inflate(layoutInflater)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

}