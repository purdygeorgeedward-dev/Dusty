package com.purdydesign.dusty;

import android.app.AlertDialog;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.InputFilter;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;

/** Draft controls update a local sample; Apply is the only write to preferences. */
final class VisualStyleDialog {
 private final MainActivity activity;
 private final String prefix;
 private Spinner family;
 private SeekBar size;
 private TextView sample, percent;
 private Button textButton, backgroundButton;
 private String text, background;

 VisualStyleDialog(MainActivity activity) {
  this.activity = activity;
  prefix = activity.keyPrefix();
  text = VisualStyle.color(activity.prefs().getString(prefix + "visual.text", ""));
  background = VisualStyle.color(activity.prefs().getString(prefix + "visual.background", ""));
 }

 private int dp(int value) { return Math.round(value*activity.getResources().getDisplayMetrics().density); }

 void show() {
  LinearLayout box = new LinearLayout(activity);
  box.setOrientation(LinearLayout.VERTICAL);
  box.setPadding(dp(20), dp(8), dp(20), 0);
  sample = new TextView(activity);
  sample.setText("The quick brown fox jumps over the lazy dog.");
  sample.setPadding(dp(12), dp(12), dp(12), dp(12));
  box.addView(sample, new LinearLayout.LayoutParams(-1,-2));

  family = new Spinner(activity);
  ArrayAdapter<String> choices = new ArrayAdapter<>(activity, android.R.layout.simple_spinner_item, VisualStyle.FONT_NAMES);
  choices.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
  family.setAdapter(choices);
  family.setSelection(VisualStyle.fontIndex(activity.prefs().getString(prefix + "visual.font", "")));
  row(box, "Font", family);

  LinearLayout scale = new LinearLayout(activity);
  scale.setGravity(android.view.Gravity.CENTER_VERTICAL);
  size = new SeekBar(activity);
  size.setMax(250);
  size.setProgress(activity.visualTextZoom()-50);
  size.setContentDescription("Text size");
  scale.addView(size, new LinearLayout.LayoutParams(0,dp(48),1));
  percent = new TextView(activity);
  percent.setGravity(android.view.Gravity.END);
  scale.addView(percent, new LinearLayout.LayoutParams(dp(55),-2));
  row(box, "Size", scale);

  textButton = new Button(activity);
  backgroundButton = new Button(activity);
  textButton.setOnClickListener(v -> pickColor(true));
  backgroundButton.setOnClickListener(v -> pickColor(false));
  row(box, "Text color", textButton);
  row(box, "Chat background", backgroundButton);
  Button advanced = new Button(activity);
  advanced.setText("Advanced");
  advanced.setOnClickListener(v -> activity.advancedTextSettings());
  box.addView(advanced, new LinearLayout.LayoutParams(-2,-2));

  family.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
   public void onItemSelected(AdapterView<?> parent, View view, int position, long id) { refresh(); }
   public void onNothingSelected(AdapterView<?> parent) { refresh(); }
  });
  size.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
   public void onProgressChanged(SeekBar bar, int value, boolean fromUser) { refresh(); }
   public void onStartTrackingTouch(SeekBar bar) {}
   public void onStopTrackingTouch(SeekBar bar) {}
  });

  ScrollView scroll = new ScrollView(activity);
  scroll.addView(box);
  AlertDialog d = new AlertDialog.Builder(activity).setTitle("Visual Style").setView(scroll)
   .setNegativeButton("Cancel",null)
   .setNeutralButton("Reset",null)
   .setPositiveButton("Apply",(dialog,which) -> {
    activity.prefs().edit().putString(prefix + "visual.font", VisualStyle.fontValue(family.getSelectedItemPosition()))
      .putString(prefix + "visual.size", String.valueOf(size.getProgress()+50))
      .putString(prefix + "visual.text",text).putString(prefix + "visual.background",background).apply();
    activity.applyTextZoom();
    activity.filter();
   }).create();
  refresh();
  d.show();
  d.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
   family.setSelection(0);
   size.setProgress(50);
   text = ""; background = "";
   refresh();
  });
 }

 private void row(LinearLayout box, String name, View control) {
  LinearLayout row = new LinearLayout(activity);
  row.setGravity(android.view.Gravity.CENTER_VERTICAL);
  TextView label = new TextView(activity);
  label.setText(name);
  if (control.getId() == View.NO_ID) control.setId(View.generateViewId());
  label.setLabelFor(control.getId());
  row.addView(label, new LinearLayout.LayoutParams(dp(112),-2));
  row.addView(control, new LinearLayout.LayoutParams(0,-2,1));
  box.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,-2));
 }

 private void refresh() {
  int zoom = size.getProgress()+50;
  String font = VisualStyle.fontValue(family.getSelectedItemPosition());
  boolean dark = (activity.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
      == Configuration.UI_MODE_NIGHT_YES;
  sample.setTypeface(font.isEmpty() ? Typeface.DEFAULT : Typeface.create(font,Typeface.NORMAL));
  sample.setTextSize(16f*zoom/100f);
  sample.setTextColor(text.isEmpty() ? (dark ? Color.WHITE : Color.BLACK) : Color.parseColor(text));
  sample.setBackgroundColor(background.isEmpty() ? (dark ? 0xff202124 : Color.WHITE) : Color.parseColor(background));
  percent.setText(zoom + "%");
  textButton.setText(text.isEmpty() ? "Site default" : text);
  backgroundButton.setText(background.isEmpty() ? "Site default" : background);
 }

 private void assign(boolean foreground,String choice) {
  if (foreground) text = choice; else background = choice;
  refresh();
 }
 private void pickColor(boolean foreground) {
  String[] labels = {"Site default","Black","White","Charcoal","Ivory","Blue","Custom hex…"};
  String[] values = {"","#000000","#FFFFFF","#202124","#FFF6E5","#1368E8"};
  new AlertDialog.Builder(activity).setTitle(foreground ? "Text color" : "Chat background")
   .setItems(labels,(d,i)-> { if(i < values.length) assign(foreground,values[i]); else customColor(foreground); })
   .setNegativeButton("Cancel",null).show();
 }
 private void customColor(boolean foreground) {
  EditText edit = new EditText(activity);
  edit.setSingleLine();
  edit.setFilters(new InputFilter[]{new InputFilter.LengthFilter(7)});
  edit.setHint("#RRGGBB");
  edit.setText(foreground ? text : background);
  LinearLayout wrap = new LinearLayout(activity);
  wrap.setPadding(dp(20),0,dp(20),0);
  wrap.addView(edit,new LinearLayout.LayoutParams(-1,-2));
  AlertDialog d = new AlertDialog.Builder(activity).setTitle("Custom hex").setView(wrap)
    .setNegativeButton("Cancel",null).setPositiveButton("Use color",null).create();
  d.show();
  d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
   String value = VisualStyle.color(edit.getText().toString());
   if(value.isEmpty()) { edit.setError("Enter six hex digits"); return; }
   assign(foreground,value);
   d.dismiss();
  });
 }
}
