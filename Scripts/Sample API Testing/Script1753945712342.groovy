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
import com.kms.katalon.core.testobject.TestObjectProperty
import com.kms.katalon.core.testobject.ConditionType
import com.kms.katalon.core.webservice.keyword.WSBuiltInKeywords as WS
import com.kms.katalon.core.webui.keyword.WebUiBuiltInKeywords as WebUI
import com.kms.katalon.core.windows.keyword.WindowsBuiltinKeywords as Windows
import internal.GlobalVariable as GlobalVariable
import org.openqa.selenium.Keys as Keys
import groovy.json.JsonSlurper

// Inject dynamic headers
def assertKeysPresent(def jsonObject, List expectedKeys, String label) {
    expectedKeys.each { key ->
        assert jsonObject.containsKey(key) : "❌ Missing key '${key}' in ${label}"
    }
    println("✅ ${label} structure matched.")
}

// ===== Headers =====
List<TestObjectProperty> headers = [
	new TestObjectProperty('x-partner-code', ConditionType.EQUALS, GlobalVariable.partnerCode),
	new TestObjectProperty('x-app-code', ConditionType.EQUALS, GlobalVariable.appCode),
	new TestObjectProperty('x-app-version', ConditionType.EQUALS, GlobalVariable.appVersion),
	new TestObjectProperty('Content-Type', ConditionType.EQUALS, 'application/json')
]

// ===== SIGN IN =====
def signInRequest = findTestObject('Object Repository/Postman/auth/email/signin/Consumer email signin with OTP')
signInRequest.setHttpHeaderProperties(headers)

def signInResponse = WS.sendRequest(signInRequest)
println("SignIn API Status Code: ${signInResponse.getStatusCode()}")

def signInJson = new JsonSlurper().parseText(signInResponse.getResponseText())
assertKeysPresent(signInJson, ['message', 'accessToken', 'refreshToken'], 'SignIn Response')

// Add Bearer Token
GlobalVariable.bearerToken = signInJson.accessToken
headers.add(new TestObjectProperty('Authorization', ConditionType.EQUALS, 'Bearer ' + GlobalVariable.bearerToken))

// ===== DEPOSIT =====
def depositRequest = findTestObject('Object Repository/Postman/wallet/deposit/Retrieve deposit information for the customer')
depositRequest.setHttpHeaderProperties(headers)

def depositResponse = WS.sendRequest(depositRequest)
println("Deposit API Status Code: ${depositResponse.getStatusCode()}")

def depositJson = new JsonSlurper().parseText(depositResponse.getResponseText())
assertKeysPresent(depositJson, ['message', 'deposits'], 'Deposit Response')

if (depositJson.deposits instanceof List && depositJson.deposits.size() > 0) {
	def deposit = depositJson.deposits[0]
	assertKeysPresent(deposit, ['chainId', 'proxyAddress', 'proxyAddressQrCode', 'contractVersion', 'tokens'], 'Deposit Item')
	if (deposit.tokens.size() > 0) {
		assertKeysPresent(deposit.tokens[0], ['address'], 'Deposit Token')
	}
}

// ===== BALANCE =====
def balanceRequest = findTestObject('Object Repository/Postman/wallet/balance/Retrieve wallet balance for the customer')
balanceRequest.setHttpHeaderProperties(headers)

def balanceResponse = WS.sendRequest(balanceRequest)
println("Balance API Status Code: ${balanceResponse.getStatusCode()}")

def balanceJson = new JsonSlurper().parseText(balanceResponse.getResponseText())
assertKeysPresent(balanceJson, ['message', 'balanceDue', 'creditLimit', 'pendingCharges', 'postedCharges', 'spendingPower'], 'Balance Response')

// ===== CARD =====
def cardRequest = findTestObject('Object Repository/Postman/card/Fetch user cards')
cardRequest.setHttpHeaderProperties(headers)

def cardResponse = WS.sendRequest(cardRequest)
println("Card API Status Code: ${cardResponse.getStatusCode()}")

def cardJson = new JsonSlurper().parseText(cardResponse.getResponseText())
assertKeysPresent(cardJson, ['message', 'cards'], 'Card Response')

if (cardJson.cards instanceof List && cardJson.cards.size() > 0) {
	def card = cardJson.cards[0]
	assertKeysPresent(card, [
		'id', 'type', 'status', 'last4Digits', 'expirationMonth', 'expirationYear',
		'amount', 'frequency', 'productType', 'productScheme', 'productCode',
		'cardName', 'isPinActivated', 'isActivated', 'offers'
	], 'Card Item')
}

// ===== TRANSACTION =====
def txnRequest = findTestObject('Object Repository/Postman/transaction/Get transactions')
txnRequest.setHttpHeaderProperties(headers)

def txnResponse = WS.sendRequest(txnRequest)
println("Transaction API Status Code: ${txnResponse.getStatusCode()}")

def txnJson = new JsonSlurper().parseText(txnResponse.getResponseText())
assertKeysPresent(txnJson, [
	'message', 'items', 'totalTransactions', 'totalSpent',
	'totalReceived', 'totalBalance', 'page', 'totalPages'
], 'Transaction Response')

if (txnJson.items instanceof List && txnJson.items.size() > 0) {
	def txn = txnJson.items[0]
	assertKeysPresent(txn, ['id', 'type', 'status', 'merchantName', 'date', 'amount', 'currency', 'localAmount'], 'Transaction Item')
	if (txn.type != 'deposit') {
		assert txn.containsKey('localCurrency') : "❌ Missing 'localCurrency' in non-deposit transaction"
	}
}