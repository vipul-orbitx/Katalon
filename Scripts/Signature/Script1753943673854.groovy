import static com.kms.katalon.core.checkpoint.CheckpointFactory.findCheckpoint
import static com.kms.katalon.core.testcase.TestCaseFactory.findTestCase
import static com.kms.katalon.core.testdata.TestDataFactory.findTestData
import static com.kms.katalon.core.testobject.ObjectRepository.findTestObject
import static com.kms.katalon.core.testobject.ObjectRepository.findWindowsObject
import com.kms.katalon.core.checkpoint.Checkpoint as Checkpoint
import com.kms.katalon.core.cucumber.keyword.CucumberBuiltinKeywords as CucumberKW
import com.kms.katalon.core.mobile.keyword.MobileBuiltInKeywords as Mobile
import com.kms.katalon.core.model.FailureHandling as FailureHandling
import com.kms.katalon.core.testcase.TestCase as TestCase
import com.kms.katalon.core.testdata.TestData as TestData
import com.kms.katalon.core.testng.keyword.TestNGBuiltinKeywords as TestNGKW
import com.kms.katalon.core.testobject.TestObject as TestObject
import com.kms.katalon.core.webservice.keyword.WSBuiltInKeywords as WS
import com.kms.katalon.core.webui.keyword.WebUiBuiltInKeywords as WebUI
import com.kms.katalon.core.windows.keyword.WindowsBuiltinKeywords as Windows
import internal.GlobalVariable as GlobalVariable
import org.openqa.selenium.Keys as Keys
import groovy.json.JsonSlurper as JsonSlurper
import javax.crypto.Mac as Mac
import javax.crypto.spec.SecretKeySpec as SecretKeySpec
import java.nio.charset.StandardCharsets as StandardCharsets

// Step 1: Read values from GlobalVariable
String partnerCode = GlobalVariable.partnerCode
String appKey = GlobalVariable.appCode
String privateKey = GlobalVariable.private_key
String timestamp = System.currentTimeMillis().toString()

// Step 2: Create message string
String message = "$partnerCode:$appKey:$timestamp"

// Step 3: Generate HMAC SHA256 signature
Mac sha256_HMAC = Mac.getInstance('HmacSHA256')
SecretKeySpec secretKeySpec = new SecretKeySpec(privateKey.getBytes(StandardCharsets.UTF_8), 'HmacSHA256')
sha256_HMAC.init(secretKeySpec)
byte[] hashBytes = sha256_HMAC.doFinal(message.getBytes(StandardCharsets.UTF_8))
String signature = hashBytes.collect({ String.format('%02x', it) }).join()

// Step 4: Set global variables
GlobalVariable.signature = signature
GlobalVariable.timestamp = timestamp

// Step 5: Debug log
println('Generated Signature: ' + signature)
println('Timestamp: ' + timestamp)

// Step 6: Send signup request and capture response
def response = WS.sendRequest(findTestObject('Signup Request'))
println("Signup API Status Code: " + response.getStatusCode())
println("Signup API Response: " + response.getResponseText())

// Step 7: Parse response
def responseText = response.getResponseText()
def json = new JsonSlurper().parseText(responseText)

// Step 8: Extract and store authToken if present
if (json.authToken) {
    GlobalVariable.authToken = json.authToken
    println('authToken: ' + GlobalVariable.authToken)
} else {
    println('authToken not found in response')
}

// Step 9: Send SignIn request
def signInResponse = WS.sendRequest(findTestObject('SignIn'))
println("SignIn API Status Code: " + signInResponse.getStatusCode())
println("SignIn API Response: " + signInResponse.getResponseText())


