package com.example.gasmeter;

import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends AppCompatActivity {

    private ImageView imgPreview;
    private TextView txtPhotoDetail, txtResult;
    private EditText edtCurrentReading, edtPrevReading, edtDaysPassed, edtRatePerUnit;
    private TextRecognizer recognizer;
    private boolean isUpdatingFields = false;

    private final ActivityResultLauncher<String> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    imgPreview.setImageURI(uri);
                    recognizeMeterFromUri(uri);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);

        imgPreview = findViewById(R.id.imgPreview);
        txtPhotoDetail = findViewById(R.id.txtPhotoDetail);
        txtResult = findViewById(R.id.txtResult);

        edtCurrentReading = findViewById(R.id.edtCurrentReading);
        edtPrevReading = findViewById(R.id.edtPrevReading);
        edtDaysPassed = findViewById(R.id.edtDaysPassed);
        edtRatePerUnit = findViewById(R.id.edtRatePerUnit);

        Button btnPickPhoto = findViewById(R.id.btnPickPhoto);
        Button btnCalculate = findViewById(R.id.btnCalculate);

        btnPickPhoto.setOnClickListener(v -> pickImageLauncher.launch("image/*"));
        btnCalculate.setOnClickListener(v -> runAutoCalculation(true));

        TextWatcher rateWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (!isUpdatingFields) {
                    runAutoCalculation(false);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        };

        edtRatePerUnit.addTextChangedListener(rateWatcher);
        edtCurrentReading.addTextChangedListener(rateWatcher);
        edtPrevReading.addTextChangedListener(rateWatcher);
        edtDaysPassed.addTextChangedListener(rateWatcher);
    }

    private void recognizeMeterFromUri(Uri uri) {
        txtPhotoDetail.setText("Meter Detail (Auto):\nPhoto scan ho rahi hai...");
        try {
            InputImage image = InputImage.fromFilePath(this, uri);
            recognizer.process(image)
                    .addOnSuccessListener(visionText -> {
                        Double detectedReading = extractMeterReading(visionText);
                        applyAutoValues(detectedReading);
                    })
                    .addOnFailureListener(e -> {
                        applyAutoValues(null);
                    });
        } catch (IOException e) {
            applyAutoValues(null);
        }
    }

    private Double extractMeterReading(Text visionText) {
        String fullText = visionText.getText();
        if (fullText == null || fullText.trim().isEmpty()) {
            return null;
        }

        List<String> candidates = new ArrayList<>();
        Matcher matcher = Pattern.compile("\\b\\d{2,6}(?:\\.\\d{1,3})?\\b").matcher(fullText);
        while (matcher.find()) {
            candidates.add(matcher.group());
        }

        if (candidates.isEmpty()) {
            return null;
        }

        // Sabse lamba/natural meter number chunna (serial numbers 7+ digits ko avoid karte hue)
        String best = candidates.get(0);
        for (String num : candidates) {
            if (num.length() >= best.length() && num.length() <= 6) {
                best = num;
            }
        }

        try {
            return Double.parseDouble(best);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void applyAutoValues(Double detectedReading) {
        isUpdatingFields = true;
        try {
            if (detectedReading != null) {
                edtCurrentReading.setText(String.valueOf(detectedReading));
            }
            if (edtPrevReading.getText().toString().trim().isEmpty()) {
                edtPrevReading.setText("0");
            }
            if (edtDaysPassed.getText().toString().trim().isEmpty()) {
                edtDaysPassed.setText("30");
            }
        } finally {
            isUpdatingFields = false;
        }

        if (detectedReading == null && edtCurrentReading.getText().toString().trim().isEmpty()) {
            txtPhotoDetail.setText("Meter Detail (Auto):\nPhoto se clear number nahi parha ja saka. Current reading likhein ya rate set karein—calculation auto hogi.");
            return;
        }

        runAutoCalculation(false);
    }

    private void runAutoCalculation(boolean showToastOnError) {
        String currStr = edtCurrentReading.getText().toString().trim();
        String prevStr = edtPrevReading.getText().toString().trim();
        String daysStr = edtDaysPassed.getText().toString().trim();
        String rateStr = edtRatePerUnit.getText().toString().trim();

        if (currStr.isEmpty() || prevStr.isEmpty() || daysStr.isEmpty() || rateStr.isEmpty()) {
            txtPhotoDetail.setText("Meter Detail (Auto):\nReading aur Rate set karein—bill yahan auto calculate hoga.");
            return;
        }

        try {
            double curr = Double.parseDouble(currStr);
            double prev = Double.parseDouble(prevStr);
            int days = Integer.parseInt(daysStr);
            double rate = Double.parseDouble(rateStr);

            if (days <= 0 || days > 31) {
                if (showToastOnError) {
                    Toast.makeText(this, "Days 1 se 31 ke darmiyan rakhein", Toast.LENGTH_SHORT).show();
                }
                return;
            }

            BillCalculator.Result res = BillCalculator.calculate(curr, prev, days, rate);

            String detailText = String.format(
                    Locale.getDefault(),
                    "Meter Detail (Auto):\nCurrent: %.3f | Prev: %.3f | Days: %d\nUsed Units: %.3f | Daily Avg: %.3f\nMonthly Est. Units: %.2f\nRate (Manual): Rs. %.2f\nEstimated Monthly Bill: Rs. %.0f",
                    curr,
                    prev,
                    days,
                    res.usedUnits,
                    res.dailyAverage,
                    res.projectedMonthlyUnits,
                    rate,
                    res.estimatedBill
            );

            txtPhotoDetail.setText(detailText);
            txtResult.setText(detailText);

        } catch (NumberFormatException e) {
            if (showToastOnError) {
                Toast.makeText(this, "Sahi numbers likhein", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (recognizer != null) {
            recognizer.close();
        }
    }
}
