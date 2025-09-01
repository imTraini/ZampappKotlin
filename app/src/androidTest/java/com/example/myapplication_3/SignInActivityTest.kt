package com.example.myapplication_3

import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.typeText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith


@RunWith(AndroidJUnit4::class)
class SignInActivityReadOnlyTest {

    @get:Rule
    var activityRule: ActivityScenarioRule<SignInActivity> =
        ActivityScenarioRule(SignInActivity::class.java)
    @Test
    fun login_withInvalidCredentials_failsAndStaysOnScreen() {
        val invalidEmail = "test.inesistente@fail.com"
        val invalidPassword = "passwordSbagliata123"


        onView(withId(R.id.emailEt))
            .perform(typeText(invalidEmail), closeSoftKeyboard())


        onView(withId(R.id.passET))
            .perform(typeText(invalidPassword), closeSoftKeyboard())


        onView(withId(R.id.button))
            .perform(click())

        onView(withId(R.id.button)).check(matches(isDisplayed()))
    }
}
