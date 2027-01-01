package com.buddyapps.appandroid;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.File;
import java.io.FileNotFoundException;

/** Non-exported, temporary read grant only; no arbitrary filesystem path. */
public final class UpdateFileProvider extends ContentProvider {
 static final String PATH="/verified.apk";
 static File file(android.content.Context c){return new File(new File(c.getCacheDir(),"suite-updates"),"verified.apk");}
 static Uri uri(android.content.Context c){return Uri.parse("content://"+c.getPackageName()+".suiteupdates"+PATH);}
 private void validate(Uri uri){
  if(!uri.equals(uri(getContext())))throw new SecurityException("Invalid update URI");
 }
 public boolean onCreate(){return true;}
 public String getType(Uri uri){validate(uri);return "application/vnd.android.package-archive";}
 public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
  validate(uri);if(!"r".equals(mode))throw new SecurityException("Read only");
  return ParcelFileDescriptor.open(file(getContext()),ParcelFileDescriptor.MODE_READ_ONLY);
 }
 public Cursor query(Uri uri,String[] projection,String selection,String[] args,String sort){
  validate(uri);String[] cols=projection!=null?projection:new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE};
  MatrixCursor c=new MatrixCursor(cols);Object[] row=new Object[cols.length];
  for(int i=0;i<cols.length;i++){if(OpenableColumns.DISPLAY_NAME.equals(cols[i]))row[i]="MouVLC-update.apk";else if(OpenableColumns.SIZE.equals(cols[i]))row[i]=file(getContext()).length();}
  c.addRow(row);return c;
 }
 public Uri insert(Uri uri,ContentValues vals){throw new UnsupportedOperationException();}
 public int update(Uri uri,ContentValues vals,String sel,String[] args){throw new UnsupportedOperationException();}
 public int delete(Uri uri,String sel,String[] args){throw new UnsupportedOperationException();}
}
