package com.mulungushi.boardinglocator

import android.app.Activity
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.net.Uri
import android.os.Bundle
import android.text.TextUtils
import android.util.Patterns
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.ArrayAdapter
import android.widget.AdapterView
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import com.mulungushi.boardinglocator.data.BoardingRepository
import com.mulungushi.boardinglocator.data.FirebaseBoardConnectService
import com.mulungushi.boardinglocator.model.AppUser
import com.mulungushi.boardinglocator.model.PropertyListing
import com.mulungushi.boardinglocator.model.SearchFilter
import com.mulungushi.boardinglocator.model.UserRole
import com.mulungushi.boardinglocator.ui.PinMapView
import java.net.URL
import java.util.Locale

class MainActivity : Activity() {
    private val pickPropertyPhotosRequest = 42

    private var currentUser: AppUser? = null
    private var showingMap = false
    private var selectedAuthRole = UserRole.STUDENT
    private val selectedPropertyPhotoUris = mutableListOf<Uri>()
    private var propertyPhotoStatus: TextView? = null

    private val pageBackground = Color.rgb(245, 247, 250)
    private val primary = Color.rgb(16, 97, 92)
    private val accent = Color.rgb(28, 115, 171)
    private val ink = Color.rgb(21, 31, 43)
    private val muted = Color.rgb(91, 104, 119)
    private val border = Color.rgb(220, 226, 233)
    private val softSurface = Color.rgb(255, 255, 255)
    private val primaryPressed = Color.rgb(11, 73, 69)
    private val actionSurface = Color.rgb(238, 246, 244)
    private val authHero = Color.rgb(12, 54, 73)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = pageBackground
        showAuthScreen()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != pickPropertyPhotosRequest || resultCode != RESULT_OK || data == null) return

        val flags = data.flags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        val clipData = data.clipData
        if (clipData != null) {
            for (index in 0 until clipData.itemCount) {
                val uri = clipData.getItemAt(index).uri
                try {
                    contentResolver.takePersistableUriPermission(uri, flags)
                } catch (_: Exception) {
                    // Some gallery apps grant temporary access only.
                }
                selectedPropertyPhotoUris += uri
            }
        } else {
            data.data?.let { uri ->
                try {
                    contentResolver.takePersistableUriPermission(uri, flags)
                } catch (_: Exception) {
                    // Some gallery apps grant temporary access only.
                }
                selectedPropertyPhotoUris += uri
            }
        }
        val count = selectedPropertyPhotoUris.size
        propertyPhotoStatus?.text = if (count == 1) "1 photo selected" else "$count photos selected"
    }

    private fun showAuthScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(pageBackground)
            setOnApplyWindowInsetsListener { view, insets ->
                view.setPadding(0, insets.systemWindowInsetTop, 0, 0)
                insets
            }
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(18), dp(20), dp(18), dp(14))
        }

        val emailInput = authInput("Email")
        val passwordInput = authInput("Password").apply {
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        }

        fun authenticate(createAccount: Boolean) {
            val email = emailInput.text.toString().trim()
            val password = passwordInput.text.toString()

            emailInput.error = null
            passwordInput.error = null

            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                emailInput.error = "Enter a valid email"
                Toast.makeText(this@MainActivity, "Enter a valid email address.", Toast.LENGTH_SHORT).show()
                return
            }
            if (password.length < 6) {
                passwordInput.error = "Use at least 6 characters"
                Toast.makeText(this@MainActivity, "Password must be at least 6 characters.", Toast.LENGTH_SHORT).show()
                return
            }
            val testRole = when (email.lowercase()) {
                "student@boardconnect.com" -> UserRole.STUDENT
                "landlord@boardconnect.com" -> UserRole.LANDLORD
                "admin@boardconnect.com" -> UserRole.ADMIN
                else -> null
            }
            val roleForLogin = testRole ?: selectedAuthRole
            val name = when (roleForLogin) {
                UserRole.LANDLORD -> "BoardConnect Landlord"
                UserRole.ADMIN -> "BoardConnect Admin"
                UserRole.STUDENT -> "BoardConnect Student"
            }

            fun openLocalMode(reason: String) {
                val fallbackUser = BoardingRepository.signInOrRegister(
                    name = name,
                    email = email,
                    phone = "+260974316706",
                    role = roleForLogin
                )
                currentUser = fallbackUser
                Toast.makeText(this@MainActivity, "Offline access: $reason", Toast.LENGTH_SHORT).show()
                openHomeFor(fallbackUser.role)
            }

            fun openAfterCloudSync(firebaseUser: AppUser) {
                currentUser = firebaseUser
                BoardingRepository.syncFromFirestore {
                    openHomeFor(firebaseUser.role)
                }
            }

            if (testRole != null) {
                FirebaseBoardConnectService.signInOrCreateUser(
                    name = name,
                    email = email,
                    phone = "+260974316706",
                    password = password,
                    role = testRole,
                    onSuccess = { firebaseUser ->
                        openAfterCloudSync(firebaseUser)
                    },
                    onError = { message ->
                        openLocalMode(message)
                    }
                )
                return
            }

            if (createAccount) {
                FirebaseBoardConnectService.createUser(
                    name = name,
                    email = email,
                    phone = "+260970000000",
                    password = password,
                    role = roleForLogin,
                    onSuccess = { firebaseUser ->
                        Toast.makeText(this@MainActivity, "Account created.", Toast.LENGTH_SHORT).show()
                        openAfterCloudSync(firebaseUser)
                    },
                    onError = { message ->
                        openLocalMode(message)
                    }
                )
            } else {
                FirebaseBoardConnectService.signInUser(
                    email = email,
                    password = password,
                    onSuccess = { firebaseUser ->
                        openAfterCloudSync(firebaseUser)
                    },
                    onError = { message ->
                        openLocalMode(message)
                    }
                )
            }
        }

        content.addView(authIntroPanel())
        content.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(Color.WHITE, Color.rgb(235, 240, 245), 24)
            elevation = dp(2).toFloat()
            setPadding(dp(18), dp(20), dp(18), dp(20))
            addView(TextView(context).apply {
                text = "Welcome back"
                textSize = 21f
                setTypeface(Typeface.DEFAULT, Typeface.BOLD)
                setTextColor(ink)
                setPadding(0, 0, 0, dp(2))
            })
            addView(TextView(context).apply {
                text = "Choose your account type, then sign in."
                textSize = 13f
                setTextColor(muted)
                setPadding(0, 0, 0, dp(10))
            })
            addView(authRoleSegment())
            addView(emailInput)
            addView(passwordInput)
            addView(authButton("Log in", true) { authenticate(createAccount = false) })
            addView(TextView(context).apply {
                text = "Need an account?"
                textSize = 12f
                setTextColor(muted)
                gravity = Gravity.CENTER
                setPadding(0, dp(8), 0, 0)
            })
            addView(authButton("Create account", false) { authenticate(createAccount = true) }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(46)).apply {
                topMargin = dp(6)
            })
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(12)
                leftMargin = dp(2)
                rightMargin = dp(2)
            }
        })

        root.addView(ScrollView(this).apply {
            isFillViewport = false
            addView(content, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        root.requestApplyInsets()
        setContentView(root)
    }

    private fun openHomeFor(role: UserRole) {
        when (role) {
            UserRole.STUDENT -> showStudentHome()
            UserRole.LANDLORD -> showLandlordDashboard()
            UserRole.ADMIN -> showAdminDashboard()
        }
    }

    private fun logOut() {
        FirebaseBoardConnectService.signOut()
        currentUser = null
        showingMap = false
        selectedPropertyPhotoUris.clear()
        propertyPhotoStatus = null
        Toast.makeText(this, "Logged out.", Toast.LENGTH_SHORT).show()
        showAuthScreen()
    }

    private fun authTopBar(): View =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), 0, dp(12), 0)
            setBackgroundColor(Color.WHITE)
            elevation = dp(3).toFloat()
            addView(TextView(context).apply {
                text = "BF"
                textSize = 13f
                gravity = Gravity.CENTER
                setTypeface(Typeface.DEFAULT, Typeface.BOLD)
                setTextColor(Color.WHITE)
                background = rounded(authHero, authHero, 14)
            }, LinearLayout.LayoutParams(dp(36), dp(36)).apply {
                rightMargin = dp(12)
            })
            addView(TextView(context).apply {
                text = "Boarding Finder"
                textSize = 18f
                gravity = Gravity.CENTER_VERTICAL
                setTypeface(Typeface.DEFAULT, Typeface.BOLD)
                setTextColor(ink)
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
            addView(TextView(context).apply {
                text = if (selectedAuthRole == UserRole.STUDENT) "Student" else "Landlord"
                textSize = 13f
                gravity = Gravity.CENTER
                setTypeface(Typeface.DEFAULT, Typeface.BOLD)
                setTextColor(primary)
                background = rounded(Color.rgb(239, 247, 245), Color.rgb(239, 247, 245), 14)
            }, LinearLayout.LayoutParams(dp(86), dp(36)))
        }.also {
            it.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(56))
        }

    private fun authIntroPanel(): View =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(12), dp(12), dp(12), dp(10))
            addView(TextView(context).apply {
                text = "BC"
                textSize = 18f
                gravity = Gravity.CENTER
                setTypeface(Typeface.DEFAULT, Typeface.BOLD)
                setTextColor(Color.WHITE)
                background = rounded(authHero, authHero, 18)
            }, LinearLayout.LayoutParams(dp(58), dp(58)))
            addView(TextView(context).apply {
                text = "BoardConnect"
                textSize = 28f
                gravity = Gravity.CENTER
                setTypeface(Typeface.DEFAULT, Typeface.BOLD)
                setTextColor(ink)
                setPadding(0, dp(12), 0, 0)
            })
            addView(TextView(context).apply {
                text = "Search rooms, compare landlords, and open directions from one place."
                textSize = 13f
                gravity = Gravity.CENTER
                setTextColor(muted)
                setPadding(dp(18), dp(6), dp(18), 0)
            })
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(12)
            }
        }

    private fun authPreviewStrip(): View =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            addView(previewTile("Near campus", "Map-ready"))
            addView(previewTile("Verified", "Landlords"))
            addView(previewTile("Quick", "Contact"))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(2)
            }
        }

    private fun previewTile(title: String, caption: String): View =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = rounded(Color.WHITE, border, 14)
            elevation = dp(2).toFloat()
            setPadding(dp(8), dp(8), dp(8), dp(8))
            addView(TextView(context).apply {
                text = title
                textSize = 12f
                gravity = Gravity.CENTER
                setTypeface(Typeface.DEFAULT, Typeface.BOLD)
                setTextColor(primary)
            })
            addView(TextView(context).apply {
                text = caption
                textSize = 11f
                gravity = Gravity.CENTER
                setTextColor(muted)
            })
            layoutParams = LinearLayout.LayoutParams(0, dp(58), 1f).apply {
                leftMargin = dp(4)
                rightMargin = dp(4)
            }
        }

    private fun dashboardHeroPanel(): View =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(authHero, authHero, 18)
            elevation = dp(5).toFloat()
            setPadding(dp(18), dp(14), dp(18), dp(14))
            addView(TextView(context).apply {
                text = "Verified campus accommodation"
                textSize = 12f
                setTypeface(Typeface.DEFAULT, Typeface.BOLD)
                setTextColor(Color.rgb(177, 219, 228))
            })
            addView(TextView(context).apply {
                text = "Find safe boarding houses near your university"
                textSize = 20f
                setTypeface(Typeface.DEFAULT, Typeface.BOLD)
                setTextColor(Color.WHITE)
                setPadding(0, dp(6), 0, dp(8))
            })
            addView(TextView(context).apply {
                text = "${BoardingRepository.getProperties().count { it.available }} available listings across ${BoardingRepository.universities.size} campuses"
                textSize = 12f
                setTextColor(Color.rgb(220, 236, 240))
            })
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, dp(12), 0, 0)
                addView(heroPill("Students"))
                addView(heroPill("Landlords"))
                addView(heroPill("Maps"))
            })
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }

    private fun heroPill(text: String): TextView =
        TextView(this).apply {
            this.text = text
            textSize = 12f
            gravity = Gravity.CENTER
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            setTextColor(Color.WHITE)
            background = rounded(Color.rgb(32, 114, 137), Color.rgb(32, 114, 137), 18)
            setPadding(dp(10), dp(5), dp(10), dp(5))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(30)).apply {
                rightMargin = dp(8)
            }
        }

    private fun authMapMark(): View =
        FrameLayout(this).apply {
            background = rounded(Color.rgb(250, 251, 252), Color.rgb(211, 216, 221), 10)
            addView(TextView(context).apply {
                text = "BF"
                textSize = 15f
                gravity = Gravity.CENTER
                setTypeface(Typeface.DEFAULT, Typeface.BOLD)
                setTextColor(Color.rgb(164, 173, 182))
            }, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            layoutParams = LinearLayout.LayoutParams(dp(74), dp(58))
        }

    private fun authInput(hint: String): EditText =
        EditText(this).apply {
            this.hint = hint
            textSize = 13f
            setSingleLine(true)
            setTextColor(ink)
            setHintTextColor(Color.rgb(118, 128, 138))
            background = rounded(Color.rgb(249, 251, 253), Color.rgb(226, 232, 238), 16)
            setPadding(dp(15), 0, dp(15), 0)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(46)).apply {
                bottomMargin = dp(10)
            }
        }

    private fun authButton(text: String, filled: Boolean, action: () -> Unit): TextView =
        authButton(text, filled, action, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(42)).apply {
            bottomMargin = dp(10)
        })

    private fun authButton(text: String, filled: Boolean, action: () -> Unit, params: LinearLayout.LayoutParams): TextView =
        TextView(this).apply {
            this.text = text
            textSize = 13f
            gravity = Gravity.CENTER
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            setTextColor(if (filled) Color.WHITE else Color.rgb(93, 101, 110))
            background = if (filled) {
                stateBackground(primary, primaryPressed, primary)
            } else {
                stateBackground(Color.WHITE, Color.rgb(246, 250, 249), border)
            }
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
            layoutParams = params
        }

    private fun authDivider(text: String): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(34))
        }
        row.addView(View(this).apply {
            setBackgroundColor(Color.rgb(224, 228, 232))
        }, LinearLayout.LayoutParams(0, dp(1), 1f))
        row.addView(TextView(this).apply {
            this.text = text
            textSize = 14f
            gravity = Gravity.CENTER
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            setTextColor(Color.rgb(102, 112, 122))
            setPadding(dp(12), 0, dp(12), 0)
        })
        row.addView(View(this).apply {
            setBackgroundColor(Color.rgb(224, 228, 232))
        }, LinearLayout.LayoutParams(0, dp(1), 1f))
        return row
    }

    private fun authRoleBar(): View =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(4))
            setBackgroundColor(Color.WHITE)
            elevation = dp(4).toFloat()
            addView(authRoleTab("Student", UserRole.STUDENT), LinearLayout.LayoutParams(0, dp(44), 1f))
            addView(View(context).apply { setBackgroundColor(border) }, LinearLayout.LayoutParams(dp(1), dp(28)))
            addView(authRoleTab("Landlord", UserRole.LANDLORD), LinearLayout.LayoutParams(0, dp(44), 1f))
        }.also {
            it.layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(56))
        }

    private fun authRoleTab(text: String, role: UserRole): TextView =
        TextView(this).apply {
            this.text = text
            textSize = 14f
            gravity = Gravity.CENTER
            setTypeface(Typeface.DEFAULT, if (selectedAuthRole == role) Typeface.BOLD else Typeface.NORMAL)
            setTextColor(if (selectedAuthRole == role) ink else muted)
            isClickable = true
            isFocusable = true
            setOnClickListener {
                selectedAuthRole = role
                showAuthScreen()
            }
        }

    private fun authRoleSegment(): View =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = rounded(Color.rgb(242, 246, 248), Color.rgb(242, 246, 248), 14)
            setPadding(dp(4), dp(4), dp(4), dp(4))
            addView(authRoleChoice("Student", "Find rooms", UserRole.STUDENT), LinearLayout.LayoutParams(0, dp(56), 1f).apply {
                rightMargin = dp(4)
            })
            addView(authRoleChoice("Landlord", "List property", UserRole.LANDLORD), LinearLayout.LayoutParams(0, dp(56), 1f).apply {
                leftMargin = dp(4)
            })
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(64)).apply {
                bottomMargin = dp(12)
            }
        }

    private fun authRoleChoice(title: String, caption: String, role: UserRole): View {
        val selected = selectedAuthRole == role
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = if (selected) {
                rounded(primary, primary, 14)
            } else {
                rounded(Color.TRANSPARENT, Color.TRANSPARENT, 14)
            }
            isClickable = true
            isFocusable = true
            setOnClickListener {
                selectedAuthRole = role
                showAuthScreen()
            }
            addView(TextView(context).apply {
                text = title
                textSize = 14f
                gravity = Gravity.CENTER
                setTypeface(Typeface.DEFAULT, Typeface.BOLD)
                setTextColor(if (selected) Color.WHITE else ink)
            })
            addView(TextView(context).apply {
                text = caption
                textSize = 11f
                gravity = Gravity.CENTER
                setTextColor(if (selected) Color.rgb(219, 241, 236) else muted)
            })
        }
    }

    private fun showStudentHome() {
        val user = currentUser ?: return showAuthScreen()
        showingMap = false

        val content = baseScroll("Find boarding houses", "Search verified listings near MU, CBU, UNZA, and UNILUS.")
        addTopActions(content, "Student: ${user.name}", "Log out") { logOut() }

        val searchInput = input("Search city, area, or keyword", "")
        searchInput.imeOptions = EditorInfo.IME_ACTION_SEARCH
        val universityOptions = listOf("All universities") + BoardingRepository.universities
        val universitySpinner = spinner(universityOptions)
        val priceInput = input("Maximum rent in Kwacha", "3500").apply { inputType = android.text.InputType.TYPE_CLASS_NUMBER }
        val availableOnly = CheckBox(this).apply {
            text = "Show available houses only"
            isChecked = true
            setTextColor(ink)
        }
        val amenityChecks = BoardingRepository.amenities.map { amenity ->
            CheckBox(this).apply {
                text = amenity
                setTextColor(ink)
            }
        }
        val resultContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(10), 0, 0)
        }

        fun collectFilter(): SearchFilter {
            val selectedAmenities = amenityChecks.filter { it.isChecked }.map { it.text.toString() }.toSet()
            return SearchFilter(
                query = searchInput.text.toString(),
                university = selectedUniversity(universitySpinner),
                maxPrice = priceInput.text.toString().toIntOrNull(),
                requiredAmenities = selectedAmenities,
                onlyAvailable = availableOnly.isChecked
            )
        }

        fun renderResults() {
            val activeFilter = collectFilter()
            resultContainer.removeAllViews()
            val results = BoardingRepository.search(activeFilter)
            resultContainer.addView(actionRow(
                secondaryButton(if (showingMap) "List view" else "Map view") {
                    showingMap = !showingMap
                    renderResults()
                },
                secondaryButton("Favorites") { showFavorites() }
            ))
            resultContainer.addView(smallText("${results.size} matching listing(s)"))

            if (showingMap) {
                val map = PinMapView(this).apply {
                    listings = results
                    onListingSelected = { showPropertyDetail(it.id) }
                }
                resultContainer.addView(map, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(360)).apply {
                    topMargin = dp(12)
                })
                resultContainer.addView(smallText("Tap a pin to open listing details. Use Directions from a listing to launch navigation."))
            } else {
                results.forEach { listing -> resultContainer.addView(propertyCard(listing, user)) }
            }
        }

        content.addView(summaryStrip())
        val searchPanel = card().apply {
            addView(panelTitle("Search"))
            addView(fieldLabel("University"))
            addView(universitySpinner)
            addView(searchInput)
            addView(priceInput)
            addView(availableOnly)
            addView(wrapChecks(amenityChecks))
            addView(fullWidthPrimaryButton("Apply filters") { renderResults() })
        }
        content.addView(searchPanel)
        content.addView(resultContainer)

        renderResults()
        setContentView(wrap(content))
    }

    private fun showFavorites() {
        val user = currentUser ?: return showAuthScreen()
        val content = baseScroll("Saved boarding houses", "Compare your shortlisted listings before contacting landlords.")
        addTopActions(content, "Student: ${user.name}") { showStudentHome() }
        val favorites = BoardingRepository.favorites(user.id)
        if (favorites.isEmpty()) {
            content.addView(infoCard("No favorites yet", "Open a property and save it to compare it here."))
        } else {
            favorites.forEach { content.addView(propertyCard(it, user)) }
        }
        setContentView(wrap(content))
    }

    private fun propertyCard(listing: PropertyListing, user: AppUser): View {
        return card().apply {
            addView(rowText(listing.title, "K${listing.pricePerMonth}/month"))
            addView(badgeRow(listing))
            addView(smallText("${listing.bedrooms} bed | ${listing.bathrooms} bath | ${if (listing.available) "Available" else "Unavailable"}"))
            addView(smallText("${listing.address} | ${listing.university}"))
            addView(smallText("Amenities: ${listing.amenities.joinToString()}"))
            val rating = BoardingRepository.averageRating(listing.id)
            addView(smallText(if (rating == 0.0) "No reviews yet" else "Rating: ${"%.1f".format(Locale.getDefault(), rating)}/5"))
            addView(actionRow(
                primaryButton("View") { showPropertyDetail(listing.id) },
                secondaryButton(if (BoardingRepository.isFavorite(user.id, listing.id)) "Unsave" else "Save") {
                    BoardingRepository.toggleFavorite(user.id, listing.id)
                    showStudentHome()
                },
                secondaryButton("Map") { openMaps(listing) }
            ))
        }
    }

    private fun showPropertyDetail(propertyId: String) {
        val user = currentUser ?: return showAuthScreen()
        val listing = BoardingRepository.getProperty(propertyId) ?: return showStudentHome()
        val content = baseScroll(listing.title, "${listing.address} | K${listing.pricePerMonth}/month")
        addTopActions(content, "Details") {
            when (currentUser?.role) {
                UserRole.LANDLORD -> showLandlordDashboard()
                UserRole.ADMIN -> showAdminDashboard()
                else -> showStudentHome()
            }
        }

        content.addView(badgeRow(listing))
        content.addView(rowText(if (listing.available) "Available now" else "Currently unavailable", "${"%.1f".format(Locale.getDefault(), BoardingRepository.averageRating(listing.id))}/5"))
        content.addView(bodyText(listing.description))
        content.addView(sectionTitle("Photos"))
        content.addView(photoStrip(listing.photos))
        content.addView(sectionTitle("Property facts"))
        content.addView(infoCard("Amenities", listing.amenities.joinToString()))
        content.addView(infoCard("House rules", listing.houseRules))
        content.addView(infoCard("Landlord", "${listing.landlordName} | ${listing.landlordPhone}"))

        content.addView(actionRow(
            primaryButton("Directions") { openMaps(listing) },
            secondaryButton("Call") { dial(listing.landlordPhone) },
            secondaryButton("SMS") { sms(listing) }
        ))
        content.addView(fullWidthSecondaryButton(if (BoardingRepository.isFavorite(user.id, listing.id)) "Remove from favorites" else "Add to favorites") {
            BoardingRepository.toggleFavorite(user.id, listing.id)
            showPropertyDetail(listing.id)
        })

        content.addView(sectionTitle("Reviews"))
        val reviews = BoardingRepository.reviewsFor(listing.id)
        if (reviews.isEmpty()) {
            content.addView(smallText("No reviews yet."))
        } else {
            reviews.forEach { review ->
                content.addView(infoCard("${review.userName} rated ${review.rating}/5", review.comment))
            }
        }

        val ratingSpinner = Spinner(this)
        ratingSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, listOf("5", "4", "3", "2", "1"))
        val commentInput = input("Write a review", "Accurate location and good communication.")
        content.addView(sectionTitle("Add review"))
        content.addView(ratingSpinner)
        content.addView(commentInput)
        content.addView(fullWidthPrimaryButton("Submit review") {
            BoardingRepository.addReview(
                user = user,
                propertyId = listing.id,
                rating = ratingSpinner.selectedItem.toString().toInt(),
                comment = commentInput.text.toString()
            )
            showPropertyDetail(listing.id)
        })

        setContentView(wrap(content))
    }

    private fun showLandlordDashboard() {
        val user = currentUser ?: return showAuthScreen()
        val content = baseScroll("Landlord dashboard", "Create listings, update availability, and manage student inquiries professionally.")
        addTopActions(content, "Landlord: ${user.name}", "Log out") { logOut() }

        if (!user.verified) {
            content.addView(infoCard("Verification pending", "An administrator must approve this landlord profile before public launch. You can still prepare listings in this prototype."))
        }

        content.addView(fullWidthPrimaryButton("Create property listing") { showCreateListing() })
        content.addView(sectionTitle("My listings"))
        val listings = BoardingRepository.getPropertiesForLandlord(user.id)
        if (listings.isEmpty()) {
            content.addView(infoCard("No listings yet", "Create your first boarding house listing with rent, amenities, rules, and map coordinates."))
        } else {
            listings.forEach { listing ->
                content.addView(card().apply {
                    addView(rowText(listing.title, "K${listing.pricePerMonth}/month"))
                    addView(badgeRow(listing))
                    addView(smallText("${listing.address} | ${listing.university}"))
                    addView(actionRow(
                        primaryButton(if (listing.available) "Unavailable" else "Available") {
                            BoardingRepository.setAvailability(listing.id, !listing.available)
                            showLandlordDashboard()
                        },
                        secondaryButton("Preview") { showPropertyDetail(listing.id) }
                    ))
                })
            }
        }
        setContentView(wrap(content))
    }

    private fun showCreateListing() {
        val landlord = currentUser ?: return showAuthScreen()
        selectedPropertyPhotoUris.clear()
        propertyPhotoStatus = null
        val content = baseScroll("New boarding house", "Add clear listing details for students comparing accommodation options.")
        addTopActions(content, "Create listing") { showLandlordDashboard() }

        val title = input("Title", "Near campus boarding house")
        val description = input("Description", "Clean rooms, reliable water, and secure yard.")
        val price = input("Monthly rent", "1800").apply { inputType = android.text.InputType.TYPE_CLASS_NUMBER }
        val address = input("Address", "Great East Road, Lusaka")
        val city = input("City", "Lusaka")
        val universitySpinner = spinner(BoardingRepository.universities)
        val latitude = input("Latitude", "-14.4339").apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL or android.text.InputType.TYPE_NUMBER_FLAG_SIGNED
        }
        val longitude = input("Longitude", "28.4464").apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL or android.text.InputType.TYPE_NUMBER_FLAG_SIGNED
        }
        universitySpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                when (universitySpinner.selectedItem.toString()) {
                    "Copperbelt University (CBU)" -> {
                        address.setText("Riverside, Kitwe")
                        city.setText("Kitwe")
                        latitude.setText("-12.8059")
                        longitude.setText("28.2416")
                    }
                    "University of Zambia (UNZA)" -> {
                        address.setText("Great East Road, Lusaka")
                        city.setText("Lusaka")
                        latitude.setText("-15.3927")
                        longitude.setText("28.3291")
                    }
                    "University of Lusaka (UNILUS)" -> {
                        address.setText("Silverest, Lusaka")
                        city.setText("Lusaka")
                        latitude.setText("-15.4332")
                        longitude.setText("28.4627")
                    }
                    else -> {
                        address.setText("East Gate Road, Kabwe")
                        city.setText("Kabwe")
                        latitude.setText("-14.4339")
                        longitude.setText("28.4464")
                    }
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
        val bedrooms = input("Bedrooms", "4").apply { inputType = android.text.InputType.TYPE_CLASS_NUMBER }
        val bathrooms = input("Bathrooms", "2").apply { inputType = android.text.InputType.TYPE_CLASS_NUMBER }
        val rules = input("House rules", "No loud music after 21:00.")
        val amenityChecks = BoardingRepository.amenities.map { amenity ->
            CheckBox(this).apply {
                text = amenity
                setTextColor(ink)
            }
        }
        val photoStatus = smallText("No photos selected").also {
            propertyPhotoStatus = it
        }

        val formPanel = card().apply {
            addView(panelTitle("Listing details"))
            listOf(title, description, price, address, city).forEach { addView(it) }
            addView(fieldLabel("Nearest university"))
            addView(universitySpinner)
            listOf(latitude, longitude, bedrooms, bathrooms, rules).forEach { addView(it) }
            addView(panelTitle("Amenities"))
            addView(wrapChecks(amenityChecks))
            addView(panelTitle("House photos"))
            addView(photoStatus)
            addView(fullWidthSecondaryButton("Select house photos") {
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "image/*"
                    putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
                }
                startActivityForResult(intent, pickPropertyPhotosRequest)
            })
            addView(fullWidthPrimaryButton("Save listing") {
                fun createListing(photoLinks: List<String>) {
                    val listing = BoardingRepository.addProperty(
                        landlord = landlord,
                        title = title.text.toString().ifBlank { "Untitled boarding house" },
                        description = description.text.toString(),
                        price = price.text.toString().toIntOrNull() ?: 0,
                        address = address.text.toString(),
                        city = city.text.toString(),
                        university = universitySpinner.selectedItem.toString(),
                        latitude = latitude.text.toString().toDoubleOrNull() ?: -14.4339,
                        longitude = longitude.text.toString().toDoubleOrNull() ?: 28.4464,
                        bedrooms = bedrooms.text.toString().toIntOrNull() ?: 1,
                        bathrooms = bathrooms.text.toString().toIntOrNull() ?: 1,
                        amenities = amenityChecks.filter { it.isChecked }.map { it.text.toString() }.toSet(),
                        rules = rules.text.toString(),
                        photos = photoLinks
                    )
                    Toast.makeText(this@MainActivity, "Saved ${listing.title}", Toast.LENGTH_SHORT).show()
                    showLandlordDashboard()
                }

                if (selectedPropertyPhotoUris.isEmpty()) {
                    createListing(emptyList())
                } else {
                    Toast.makeText(this@MainActivity, "Uploading house photos...", Toast.LENGTH_SHORT).show()
                    BoardingRepository.uploadPropertyPhotos(
                        landlordId = landlord.id,
                        photoUris = selectedPropertyPhotoUris.toList(),
                        onSuccess = { photoLinks -> createListing(photoLinks) },
                        onError = { message ->
                            Toast.makeText(this@MainActivity, "Photo upload failed: $message", Toast.LENGTH_LONG).show()
                        }
                    )
                }
            })
        }
        content.addView(formPanel)
        setContentView(wrap(content))
    }

    private fun showAdminDashboard() {
        val content = baseScroll("Admin dashboard", "Verify landlords, moderate listings, and keep the marketplace trustworthy.")
        addTopActions(content, "Administrator", "Log out") { logOut() }

        val landlords = BoardingRepository.getUsers(UserRole.LANDLORD)
        content.addView(infoCard("Platform snapshot", "${BoardingRepository.universities.size} universities | ${BoardingRepository.getProperties().size} listings | ${landlords.count { it.verified }} approved landlords | ${landlords.count { !it.verified }} pending landlords"))

        content.addView(sectionTitle("Landlord approvals"))
        landlords.forEach { landlord ->
            content.addView(card().apply {
                addView(rowText(landlord.name, if (landlord.verified) "Approved" else "Pending"))
                addView(smallText("${landlord.email} | ${landlord.phone}"))
                if (!landlord.verified) {
                    addView(primaryButton("Approve landlord") {
                        BoardingRepository.approveLandlord(landlord.id)
                        showAdminDashboard()
                    })
                }
            })
        }

        content.addView(sectionTitle("Listing moderation"))
        BoardingRepository.getProperties().forEach { listing ->
            content.addView(card().apply {
                addView(rowText(listing.title, universityCode(listing.university)))
                addView(badgeRow(listing))
                addView(smallText("${listing.landlordName} | ${listing.address}"))
                addView(actionRow(
                    secondaryButton("Preview") { showPropertyDetail(listing.id) },
                    dangerButton("Remove") {
                        BoardingRepository.removeProperty(listing.id)
                        showAdminDashboard()
                    }
                ))
            })
        }

        setContentView(wrap(content))
    }

    private fun openMaps(listing: PropertyListing) {
        val label = Uri.encode(listing.title)
        val uri = Uri.parse("geo:${listing.latitude},${listing.longitude}?q=${listing.latitude},${listing.longitude}($label)")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage("com.google.android.apps.maps")
        }
        if (intent.resolveActivity(packageManager) != null) {
            startActivity(intent)
        } else {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/?api=1&query=${listing.latitude},${listing.longitude}")))
        }
    }

    private fun dial(phone: String) {
        startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
    }

    private fun sms(listing: PropertyListing) {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${listing.landlordPhone}")).apply {
            putExtra("sms_body", "Hello ${listing.landlordName}, I am interested in ${listing.title}. Is it still available?")
        }
        startActivity(intent)
    }

    private fun baseScroll(title: String, subtitle: String): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(30), dp(20), dp(28))
            setBackgroundColor(pageBackground)
            addView(TextView(context).apply {
                text = title
                textSize = 25f
                setTypeface(Typeface.DEFAULT, Typeface.BOLD)
                setTextColor(ink)
            })
            addView(TextView(context).apply {
                text = subtitle
                textSize = 15f
                setTextColor(muted)
                setPadding(0, dp(10), 0, dp(22))
            })
        }
    }

    private fun wrap(content: LinearLayout): ScrollView =
        ScrollView(this).apply {
            setBackgroundColor(pageBackground)
            setOnApplyWindowInsetsListener { view, insets ->
                view.setPadding(0, insets.systemWindowInsetTop, 0, insets.systemWindowInsetBottom)
                insets
            }
            addView(content, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            requestApplyInsets()
        }

    private fun addTopActions(content: LinearLayout, label: String, buttonText: String = "Back", backAction: () -> Unit) {
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(actionSurface, Color.rgb(225, 235, 232))
            setPadding(dp(6), dp(6), dp(10), dp(6))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(10)
            }
        }
        top.addView(secondaryButton(buttonText) { backAction() }, LinearLayout.LayoutParams(dp(92), dp(42)).apply {
            rightMargin = dp(10)
        })
        top.addView(TextView(this).apply {
            text = label
            textSize = 13f
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            setTextColor(muted)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        content.addView(top)
    }

    private fun summaryStrip(): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(12)
            }
        }
        row.addView(metricCard(BoardingRepository.universities.size.toString(), "Universities"), LinearLayout.LayoutParams(0, dp(76), 1f).apply {
            rightMargin = dp(6)
        })
        row.addView(metricCard(BoardingRepository.getProperties().count { it.available }.toString(), "Available"), LinearLayout.LayoutParams(0, dp(76), 1f).apply {
            leftMargin = dp(3)
            rightMargin = dp(3)
        })
        row.addView(metricCard(BoardingRepository.getProperties().size.toString(), "Listings"), LinearLayout.LayoutParams(0, dp(76), 1f).apply {
            leftMargin = dp(6)
        })
        return row
    }

    private fun metricCard(value: String, label: String): View =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = rounded(Color.WHITE, border)
            elevation = dp(1).toFloat()
            addView(TextView(context).apply {
                text = value
                textSize = 20f
                setTypeface(Typeface.DEFAULT, Typeface.BOLD)
                setTextColor(primary)
                gravity = Gravity.CENTER
            })
            addView(TextView(context).apply {
                text = label
                textSize = 12f
                setTextColor(muted)
                gravity = Gravity.CENTER
            })
        }

    private fun spinner(values: List<String>): Spinner {
        val items = ArrayAdapter(this, android.R.layout.simple_spinner_item, values).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        return Spinner(this).apply {
            adapter = items
            background = rounded(Color.WHITE, border)
            setPadding(dp(8), 0, dp(8), 0)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)).apply {
                bottomMargin = dp(10)
            }
        }
    }

    private fun selectedUniversity(spinner: Spinner): String? {
        val value = spinner.selectedItem?.toString().orEmpty()
        return if (value == "All universities") null else value
    }

    private fun fieldLabel(text: String): TextView =
        TextView(this).apply {
            this.text = text
            textSize = 13f
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            setTextColor(muted)
            setPadding(0, dp(4), 0, dp(4))
        }

    private fun panelTitle(text: String): TextView =
        TextView(this).apply {
            this.text = text
            textSize = 17f
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            setTextColor(ink)
            setPadding(0, 0, 0, dp(12))
        }

    private fun input(hint: String, value: String = ""): EditText =
        EditText(this).apply {
            this.hint = hint
            setText(value)
            textSize = 15f
            setSingleLine(false)
            minLines = 1
            maxLines = 3
            setTextColor(ink)
            setHintTextColor(Color.rgb(122, 132, 142))
            background = rounded(Color.WHITE, border)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(10)
            }
        }

    private fun card(): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(softSurface, border, 14)
            elevation = dp(3).toFloat()
            setPadding(dp(14), dp(14), dp(14), dp(14))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(12)
            }
        }

    private fun badgeRow(listing: PropertyListing): View {
        val row = row()
        row.addView(badge(universityCode(listing.university), accent, Color.WHITE))
        row.addView(badge(if (listing.available) "Available" else "Unavailable", if (listing.available) primary else Color.rgb(111, 121, 133), Color.WHITE))
        row.addView(badge(listing.city, Color.rgb(237, 242, 247), ink))
        return row
    }

    private fun badge(text: String, fill: Int, textColor: Int): TextView =
        TextView(this).apply {
            this.text = text
            textSize = 12f
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            setTextColor(textColor)
            gravity = Gravity.CENTER
            background = rounded(fill, fill)
            setPadding(dp(10), dp(4), dp(10), dp(4))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(30)).apply {
                rightMargin = dp(6)
            }
        }

    private fun universityCode(university: String): String =
        when {
            university.contains("CBU", ignoreCase = true) -> "CBU"
            university.contains("UNZA", ignoreCase = true) -> "UNZA"
            university.contains("UNILUS", ignoreCase = true) -> "UNILUS"
            university.contains("Mulungushi", ignoreCase = true) -> "MU"
            else -> "Campus"
        }

    private fun infoCard(title: String, body: String): View =
        card().apply {
            addView(TextView(context).apply {
                text = title
                textSize = 16f
                setTypeface(Typeface.DEFAULT, Typeface.BOLD)
                setTextColor(ink)
            })
            addView(bodyText(body))
        }

    private fun photoStrip(labels: List<String>): View {
        val grid = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        val values = labels.ifEmpty { listOf("Exterior", "Bedroom", "Kitchen", "Bathroom") }
        values.take(4).chunked(2).forEach { pair ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            pair.forEachIndexed { index, label ->
                row.addView(photoTile(label, index), LinearLayout.LayoutParams(0, dp(112), 1f).apply {
                    setMargins(dp(3), dp(4), dp(3), dp(6))
                })
            }
            if (pair.size == 1) {
                row.addView(View(this), LinearLayout.LayoutParams(0, dp(112), 1f).apply {
                    setMargins(dp(3), dp(4), dp(3), dp(6))
                })
            }
            grid.addView(row)
        }
        return grid
    }

    private fun photoTile(label: String, index: Int): View =
        FrameLayout(this).apply {
            background = rounded(Color.rgb(225, 237, 232), Color.rgb(200, 218, 210), 16)
            clipToOutline = true
            addView(ImageView(context).apply {
                scaleType = ImageView.ScaleType.CENTER_CROP
                when {
                    label.startsWith("content://") || label.startsWith("file://") -> setImageURI(Uri.parse(label))
                    label.startsWith("http://") || label.startsWith("https://") -> loadRemoteImage(this, label, index)
                    else -> setImageResource(photoResourceFor(label, index))
                }
            }, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            addView(View(context).apply {
                setBackgroundColor(Color.argb(76, 0, 0, 0))
            }, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            addView(TextView(context).apply {
                text = if (label.startsWith("content://") || label.startsWith("file://") || label.startsWith("http")) {
                    "House photo"
                } else {
                    label
                }
                gravity = Gravity.BOTTOM or Gravity.START
                setPadding(dp(10), 0, dp(10), dp(9))
                setTextColor(Color.WHITE)
                setTypeface(Typeface.DEFAULT, Typeface.BOLD)
                textSize = 12f
            }, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    private fun loadRemoteImage(imageView: ImageView, url: String, fallbackIndex: Int) {
        imageView.setImageResource(photoResourceFor("Exterior", fallbackIndex))
        Thread {
            val bitmap = runCatching {
                URL(url).openStream().use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
            if (bitmap != null) {
                runOnUiThread {
                    imageView.setImageBitmap(bitmap)
                }
            }
        }.start()
    }

    private fun photoResourceFor(label: String, index: Int): Int {
        val key = label.lowercase(Locale.getDefault())
        return when {
            key.contains("kitchen") -> R.drawable.boarding_photo_3
            key.contains("bath") -> R.drawable.boarding_photo_5
            key.contains("gate") || key.contains("exterior") || key.contains("front") -> R.drawable.boarding_photo_1
            key.contains("study") || key.contains("desk") -> R.drawable.boarding_photo_2
            key.contains("parking") || key.contains("courtyard") -> R.drawable.boarding_photo_6
            else -> listOf(
                R.drawable.boarding_photo_1,
                R.drawable.boarding_photo_2,
                R.drawable.boarding_photo_3,
                R.drawable.boarding_photo_5,
                R.drawable.boarding_photo_6
            )[index % 5]
        }
    }

    private fun wrapChecks(checks: List<CheckBox>): View {
        val container = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        checks.chunked(2).forEach { pair ->
            val row = row()
            pair.forEach { row.addView(it, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)) }
            container.addView(row)
        }
        return container
    }

    private fun sectionTitle(text: String): TextView =
        TextView(this).apply {
            this.text = text
            textSize = 18f
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            setTextColor(ink)
            setPadding(0, dp(12), 0, dp(6))
        }

    private fun rowText(left: String, right: String): View {
        val row = row()
        row.addView(TextView(this).apply {
            text = left
            textSize = 17f
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            setTextColor(ink)
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(TextView(this).apply {
            text = right
            textSize = 14f
            gravity = Gravity.END
            setTextColor(primary)
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
        })
        return row
    }

    private fun bodyText(text: String): TextView =
        TextView(this).apply {
            this.text = text
            textSize = 15f
            setTextColor(muted)
            setPadding(0, dp(6), 0, dp(4))
        }

    private fun smallText(text: String): TextView =
        TextView(this).apply {
            this.text = text
            textSize = 14f
            setTextColor(muted)
            setPadding(0, dp(4), 0, dp(4))
        }

    private fun row(): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(4)
                bottomMargin = dp(4)
            }
        }

    private fun actionRow(vararg buttons: TextView): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(Color.rgb(249, 251, 252), Color.rgb(232, 238, 242), 12)
            setPadding(dp(6), dp(6), dp(6), dp(6))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(12)
            }
            buttons.forEachIndexed { index, button ->
                addView(button, LinearLayout.LayoutParams(0, dp(44), 1f).apply {
                    leftMargin = if (index == 0) 0 else dp(4)
                    rightMargin = if (index == buttons.lastIndex) 0 else dp(4)
                })
            }
        }

    private fun primaryButton(text: String, action: () -> Unit): TextView =
        styledButton(text, primary, primaryPressed, primary, Color.WHITE, false, action)

    private fun secondaryButton(text: String, action: () -> Unit): TextView =
        styledButton(text, Color.WHITE, Color.rgb(236, 244, 242), border, primary, false, action)

    private fun dangerButton(text: String, action: () -> Unit): TextView =
        styledButton(text, Color.rgb(255, 244, 242), Color.rgb(251, 229, 225), Color.rgb(244, 199, 192), Color.rgb(175, 46, 36), false, action)

    private fun fullWidthPrimaryButton(text: String, action: () -> Unit): TextView =
        styledButton(text, primary, primaryPressed, primary, Color.WHITE, true, action)

    private fun fullWidthSecondaryButton(text: String, action: () -> Unit): TextView =
        styledButton(text, Color.WHITE, Color.rgb(236, 244, 242), border, primary, true, action)

    private fun styledButton(
        text: String,
        fill: Int,
        pressedFill: Int,
        stroke: Int,
        textColor: Int,
        fullWidth: Boolean,
        action: () -> Unit
    ): TextView =
        TextView(this).apply {
            this.text = text
            textSize = 14f
            gravity = Gravity.CENTER
            setTypeface(Typeface.DEFAULT, Typeface.BOLD)
            setTextColor(textColor)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            includeFontPadding = false
            background = stateBackground(fill, pressedFill, stroke)
            isClickable = true
            isFocusable = true
            setPadding(dp(16), 0, dp(16), 0)
            minHeight = dp(42)
            setOnClickListener { action() }
            layoutParams = LinearLayout.LayoutParams(
                if (fullWidth) ViewGroup.LayoutParams.MATCH_PARENT else ViewGroup.LayoutParams.WRAP_CONTENT,
                dp(46)
            ).apply {
                rightMargin = if (fullWidth) 0 else dp(8)
                topMargin = dp(8)
                bottomMargin = if (fullWidth) dp(2) else 0
            }
        }

    private fun rounded(fill: Int, stroke: Int, radius: Int = 8): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(radius).toFloat()
            setColor(fill)
            setStroke(dp(1), stroke)
        }

    private fun stateBackground(fill: Int, pressedFill: Int, stroke: Int): StateListDrawable =
        StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), rounded(pressedFill, stroke))
            addState(intArrayOf(android.R.attr.state_focused), rounded(pressedFill, stroke))
            addState(intArrayOf(), rounded(fill, stroke))
        }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()
}
