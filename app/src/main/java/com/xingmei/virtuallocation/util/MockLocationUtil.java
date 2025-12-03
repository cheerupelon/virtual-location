package com.xingmei.virtuallocation.util;

import android.content.Context;
import android.location.Criteria;
import android.location.Location;
import android.location.LocationManager;
import android.location.LocationProvider;
import android.os.SystemClock;
import android.util.Log;

import com.amap.api.maps.model.LatLng;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

public class MockLocationUtil {

    // 待添加的provider列表
    private static final List<String> toTestProviderList = Arrays.asList(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.FUSED_PROVIDER, LocationManager.PASSIVE_PROVIDER);

    private static List<String> testProviderList;

    private static boolean mockPause = false;

    private static boolean enableMock(Context context) {
        // Android 6.0以下，可以通过Settings.Secure.ALLOW_MOCK_LOCATION获取是否 允许模拟位置，值 1：允许模拟位置 0：不允许
        // Android 6.0及以上，弃用Settings.Secure.ALLOW_MOCK_LOCATION变量，没有 允许模拟位置 选项，增加 选择模拟位置信息应用 ，此时需要选择当前应用，才可以addTestProvider
        // 但是Android 6.0是谷歌2015年发布的，时间太久远了，故我这里不考虑之前的版本了
        // 通过是否能够成功执行addTestProvider方法来进行判断，如果没有选择当前的应用，则addTestProvider会抛出异常
        testProviderList = new ArrayList<>();
        return addTestProvider("gps", context);
    }

    public static boolean mockLocation(LatLng latLng, Context context) {
        // LocationManager mLocationManager = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        // List<String> providers = mLocationManager.getAllProviders();
        // oppo手机返回这4种provider ["passive","network","fused","gps"]
        boolean canMock = enableMock(context);
        if (!canMock) {
            return false;
        }
        addAllTestProvider(context);
        new Thread(new MockLocationThread(latLng, testProviderList, context)).start();
        return true;
    }

    public static void disableMockLocation(Context context) {
        LocationManager mLocationManager = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        for (int i = 0; i < testProviderList.size(); i++) {
            mLocationManager.removeTestProvider(testProviderList.get(i));
        }
    }

    private static boolean addTestProvider(String providerName, Context context) {
        LocationManager mLocationManager = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        LocationProvider provider = mLocationManager.getProvider(providerName);
        try {
            if (provider != null) {
                mLocationManager.addTestProvider(provider.getName(), provider.requiresNetwork(), provider.requiresSatellite(), provider.requiresCell(), provider.hasMonetaryCost(), provider.supportsAltitude(), provider.supportsSpeed(), provider.supportsBearing(), provider.getPowerRequirement(), provider.getAccuracy());
            } else {
                if (providerName.equals(LocationManager.GPS_PROVIDER)) {//模拟gps模块定位信息
                    mLocationManager.addTestProvider(providerName, true, true, false, false, true, true, true, Criteria.POWER_HIGH, Criteria.ACCURACY_FINE);
                } else if (providerName.equals(LocationManager.NETWORK_PROVIDER)) { //模拟网络定位信息
                    mLocationManager.addTestProvider(providerName, true, false, true, false, false, false, false, Criteria.POWER_LOW, Criteria.ACCURACY_FINE);
                } else {
                    mLocationManager.addTestProvider(providerName, false, false, false, false, true, true, true, Criteria.POWER_LOW, Criteria.ACCURACY_FINE);
                }
            }
            mLocationManager.setTestProviderEnabled(providerName, true);
            mLocationManager.setTestProviderStatus(providerName, LocationProvider.AVAILABLE, null, System.currentTimeMillis());
            testProviderList.add(providerName);
        } catch (Exception e) {
            Log.e("provider", "添加测试provider失败");
            return false;
        }
        return true;
    }

    private static void addAllTestProvider(Context context) {
        for (int i = 0; i < toTestProviderList.size(); i++) {
            if (LocationManager.GPS_PROVIDER.equals(toTestProviderList.get(i))) {
                continue;
            }
            if (LocationManager.PASSIVE_PROVIDER.equals(toTestProviderList.get(i))) {
                continue;
            }
            addTestProvider(toTestProviderList.get(i), context);
        }
    }

    protected static Location convertToLocation(String providerName, LatLng latLng) {
        Location location = new Location(providerName);
        location.setLatitude(latLng.latitude);
        location.setLongitude(latLng.longitude);
        location.setAccuracy((float) 1.2);
        location.setTime(new Date().getTime());
        location.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());
        return location;
    }

    protected static boolean getMockPause() {
        return mockPause;
    }

    public static void setMockPause(boolean mockPause) {
        MockLocationUtil.mockPause = mockPause;
    }
}

class MockLocationThread implements Runnable {

    private final LatLng latLng;
    private final Context context;
    private final List<String> testProviderList;

    public MockLocationThread(LatLng latLng, List<String> testProviderList, Context context) {
        this.latLng = latLng;
        this.testProviderList = testProviderList;
        this.context = context;
    }

    @Override
    public void run() {
        LocationManager mLocationManager = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        while (true) {
            try {
                if (MockLocationUtil.getMockPause()) {
                    break;
                }
                try {
                    // 模拟位置（addTestProvider成功的前提下）
                    for (int i = 0; i < testProviderList.size(); i++) {
                        mLocationManager.setTestProviderLocation(testProviderList.get(i), MockLocationUtil.convertToLocation(testProviderList.get(i), latLng));
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    // 防止用户在软件运行过程中关闭模拟位置或选择其他应用
                    MockLocationUtil.disableMockLocation(context.getApplicationContext());
                }
                Thread.sleep(3000);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }
}
