Chat filter that can configure and replace the words in the list with ******
Make it support chinese in both ways simplified and traditional, and also support english. 

Commands:
/hippochatfilter
/hchat reload - reload the config file
/hchat add <word> - add a word to the filter list
/hchat remove <word> - remove a word from the filter list
/hchat list - list all the words in the filter list


# Plan
Create a minecraft plugin that can filter out bad words in chat. The plugin will have a configurable list of bad words that can be replaced with "******" when they are detected in the chat messages.
The plugin will have the following features:
1. A command to add bad words to the list.
2. A command to remove bad words from the list.
3. A command to list all the bad words currently in the list.
4. A configuration file to store the list of bad words and the replacement string (default is "******").
5. The plugin will listen to chat events and replace any bad words with the replacement


config.yml
```yaml
replacement: "fixed/dynamic"
# if fixed, all bad words will be replaced with "******"
# if dynamic, the bad words will be replaced with the same number of asterisks as the length of the bad word

wordlist:
  - https://github.com/dablelv/dirty-cnwords/blob/master/curse/all.txt
  - https://github.com/coffee-and-fun/google-profanity-words/blob/main/data/en.txt
```

custom.yml
```yaml
list:
    - badword1
    - badword2
```


https://github.com/dablelv/dirty-cnwords/tree/master
https://github.com/coffee-and-fun/google-profanity-words/blob/main/data/en.txt