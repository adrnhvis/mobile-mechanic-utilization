package com.adrnhvis.mechanicutilization;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.clearText;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.typeText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;

import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.adrnhvis.mechanicutilization.ui.login.LoginActivity;

import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Alur login → dashboard (AC-M-01) dan kegagalan login (AC-M-02).
 * Butuh server Laravel jalan di 10.0.2.2:8000 dengan akun uji. Kredensial dibaca dari
 * argumen instrumentasi (soh_email, soh_password) agar tidak tersimpan di repo.
 */
@RunWith(AndroidJUnit4.class)
public class LoginFlowTest {

    @Rule
    public ActivityScenarioRule<LoginActivity> rule = new ActivityScenarioRule<>(LoginActivity.class);

    /** Menunggu form login siap diisi. Tes gagal jelas bila form tidak muncul dalam batas waktu. */
    private static void tungguFormAktif() {
        for (int i = 0; i < 50; i++) {
            if (formTampil()) {
                return;
            }
            try {
                Thread.sleep(200);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                return;
            }
        }
        throw new AssertionError("form login tidak tampil dalam 10 detik");
    }

    private static boolean formTampil() {
        try {
            onView(withId(R.id.et_email)).check(matches(isDisplayed()));
            return true;
        } catch (Throwable belum) {
            return false;
        }
    }

    /** Menunggu sebuah view tampil (balasan server bersifat asinkron). */
    private static void tungguTampil(int idView) {
        for (int i = 0; i < 100; i++) {
            try {
                onView(withId(idView)).check(matches(isDisplayed()));
                return;
            } catch (Throwable belum) {
                try {
                    Thread.sleep(100);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
        throw new AssertionError("view " + idView + " tidak tampil dalam 10 detik");
    }


    @Test
    public void login_salah_menampilkan_pesan_di_bawah_email() {
        tungguFormAktif();
        onView(withId(R.id.et_email)).perform(clearText(), typeText("salah@example.test"), closeSoftKeyboard());
        onView(withId(R.id.et_password)).perform(clearText(), typeText("salah-sekali"), closeSoftKeyboard());
        onView(withId(R.id.btn_login)).perform(click());

        tungguTampil(R.id.tv_error);
        onView(withId(R.id.tv_error)).check(matches(isDisplayed()));
        onView(withId(R.id.tv_error)).check(matches(withText(R.string.login_error_credentials)));
    }

    @Test
    public void login_benar_membuka_dashboard() {
        String email = androidx.test.platform.app.InstrumentationRegistry.getArguments().getString("soh_email", "");
        String password = androidx.test.platform.app.InstrumentationRegistry.getArguments().getString("soh_password", "");
        org.junit.Assume.assumeTrue("kredensial uji belum diberikan", !email.isEmpty() && !password.isEmpty());

        tungguFormAktif();
        onView(withId(R.id.et_email)).perform(clearText(), typeText(email), closeSoftKeyboard());
        onView(withId(R.id.et_password)).perform(clearText(), typeText(password), closeSoftKeyboard());
        onView(withId(R.id.btn_login)).perform(click());

        tungguTampil(R.id.tv_period);
        onView(withId(R.id.tv_period)).check(matches(isDisplayed()));
    }
}

