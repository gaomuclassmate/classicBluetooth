package com.quick.blu

import android.app.Activity
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.viewbinding.ViewBinding

abstract class BaseActivity<T: ViewBinding>: AppCompatActivity() {

    lateinit var binding:T
    var toast: Toast? = null

    protected abstract fun inflateBinding(inflater: LayoutInflater): T

    override fun onCreate(savedInstanceState: Bundle?) {


        super.onCreate(savedInstanceState)
        binding = inflateBinding(layoutInflater)
        setContentView(binding.root)
        initAction()
        initView()
        initListener()

    }

    open fun initListener(){}

    open fun initView(){

    }

     open fun initAction(){

    }

    fun toastShow(activity: Activity, text: String){
        if (toast == null){
            toast = Toast.makeText(activity,text, Toast.LENGTH_SHORT)
        }
        toast?.setText(text)
        toast?.show()
    }
}