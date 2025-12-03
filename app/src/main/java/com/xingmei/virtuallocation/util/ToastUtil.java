package com.xingmei.virtuallocation.util;

import android.content.Context;
import android.widget.Toast;

public class ToastUtil {

    public static void toast(String msg, int duration, Context context) {
        Toast toast = Toast.makeText(context, msg, duration);
        toast.show();
    }
}
