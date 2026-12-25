package dev.gradle.toolkit.multirepo

import dev.gradle.toolkit.multirepo.git.RawGitArguments
import spock.lang.Specification

class RawGitArgumentsSpec extends Specification {
    def "splits #command"() {
        expect:
        RawGitArguments.parse(command) == expected

        where:
        command                          | expected
        null                             | []
        '  '                             | []
        ' log   -1 '                     | ['log', '-1']
        'log --format="%h %s"'           | ['log', '--format=%h %s']
        'commit -m"First release"'       | ['commit', '-mFirst release']
        "commit -m 'say \"hi\"'"         | ['commit', '-m', 'say "hi"']
        'commit -m "don\'t"'             | ['commit', '-m', "don't"]
        'commit -m ""'                   | ['commit', '-m', '']
        'add C:\\work\\a.txt'            | ['add', 'C:\\work\\a.txt']
    }

    def "rejects unbalanced quotes"() {
        when:
        RawGitArguments.parse('commit -m "oops')

        then:
        thrown(IllegalArgumentException)
    }
}
