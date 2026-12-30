package com.theakram.helium.demo.data

enum class Sample(val address: String, val title: String, val note: String, val html: String) {
    Yours(
        "your-html",
        "Your own HTML",
        "Edit the HTML, the page updates as you type.",
        """
        <!doctype html>
        <title>My page</title>
        <h1>Hello, Compose</h1>
        <p>This page is drawn by <b>Compose</b>, from the tree that
        <a href="https://github.com/Akramhussain4/Helium">Helium</a> makes of the HTML.</p>
        <h2>Things to try</h2>
        <ul>
          <li>Change some of this text
          <li>Add an <code>&lt;h2&gt;</code>
          <li>Leave out a closing tag
        </ul>
        <table>
          <tr><th>Balloon<th>Filled with
          <tr><td>Party<td>Helium
          <tr><td>Hot air<td>Hot air
        </table>
        <blockquote>There is no web view here.</blockquote>
        """.trimIndent(),
    ),
    Broken(
        "broken-html",
        "Broken HTML",
        "Almost every line here is broken. Helium fixes it the same way a browser would.",
        """
        <title>Café</title>
        <h1>Today's menu</h2>
        <p>Soup <b>of the <i>day</b> is</i> leek &amp potato
        <p>Fish <strong>&amp chips
        <p>Bread</strong></section>
        <table>
          Prices in pounds
          <tr><th>Dish<th>Price
          <tr><td>Soup<td>4
          <tr><td>Fish<td>9
        </table>
        <ul><li>Open until six<li>Closed on <a href=https://example.com class="a"class=b>Sunday</a>
        """.trimIndent(),
    ),
    ;

    companion object {
        fun at(address: String): Sample? = entries.firstOrNull { it.address == address }
    }
}
