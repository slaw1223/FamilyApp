package com.example.familyapp.services;


import android.content.Context;

import java.io.File;
import java.io.IOException;

public class FileService {

    public File createTempFile(Context context){
        try{
            return File.createTempFile("user_temp_", null, context.getCacheDir());
        }
        catch (IOException e){
            e.printStackTrace();
            return null;
        }
    }

//    public void save

}
